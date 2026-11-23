import { S3Client, GetObjectCommand, DeleteObjectCommand, HeadObjectCommand } from '@aws-sdk/client-s3';
import { fileTypeFromBuffer } from 'file-type';
import { Client } from 'pg';
import { SecretsManagerClient, GetSecretValueCommand } from '@aws-sdk/client-secrets-manager';

const s3Client = new S3Client({});

const DETECTION_BYTE_RANGE = 'bytes=0-4100';

async function getCredentials() {
  const secretName = 'supabaseDb';

  const secretsClient = new SecretsManagerClient({
    region: 'us-east-1',
  });

  try {
    let response = await secretsClient.send(
      new GetSecretValueCommand({
        SecretId: secretName,
        VersionStage: 'AWSCURRENT', // VersionStage defaults to AWSCURRENT if unspecified
      })
    );

    let credentials = JSON.parse(response.SecretString);
    return credentials;
  } catch (error) {
    console.error(JSON.stringify({
      level: 'ERROR',
      message: 'Failed to get secret manager credentials',
    }));
  }
}

async function getDbClient() {
  const creds = await getCredentials();
  const dbClient = new Client({
    host: creds.host,
    port: creds.port,
    user: creds.username,
    password: creds.password,
    database: creds.dbname,
    connectionTimeoutMillis: 3000,
  });
  try {
    await dbClient.connect();
  } catch (e) {
    console.error(JSON.stringify({
      level: 'ERROR',
      message: 'Database connection failed'
    }));
  }
  return dbClient;
}

export const handler = async (event) => {
  const dbClient = await getDbClient();

  try {
    for (const record of event.Records) {
      const bucket = record.s3.bucket.name;
      const key = decodeURIComponent(record.s3.object.key.replace(/\+/g, ' '));

      await processRecord(dbClient, bucket, key);
    }
  } finally {
    await dbClient.end();
  }
};

async function processRecord(dbClient, bucket, key) {
  const declaredContentType = await getDeclaredContentType(bucket, key);
  const actualContentType = await detectActualContentType(bucket, key);

  const mimeTypeIsConsistent =
    actualContentType !== null && actualContentType === declaredContentType;

  if (!mimeTypeIsConsistent) {
    console.log(JSON.stringify({
      level: 'INFO',
      message: 'Mime type mismatch, rejecting file',
      bucket,
      key,
      declaredContentType,
      actualContentType,
    }));

    await rejectFile(dbClient, key);
    await deleteObject(bucket, key);
    return;
  }

  const result = await markMimeCheckPassed(dbClient, key);

  console.log(JSON.stringify({
    level: 'INFO',
    message: 'Mime type check passed',
    bucket,
    key,
    fileStatus: result?.status,
  }));

  // If malware_check hasn't resolved yet, or already failed, there's
  // nothing further for this Lambda to do. Approval, if it happens, is
  // decided entirely inside the atomic update above.
}

async function getDeclaredContentType(bucket, key) {
  const command = new HeadObjectCommand({ Bucket: bucket, Key: key });
  const response = await s3Client.send(command);
  return response.ContentType ?? null;
}

async function detectActualContentType(bucket, key) {
  const command = new GetObjectCommand({
    Bucket: bucket,
    Key: key,
    Range: DETECTION_BYTE_RANGE,
  });

  const response = await s3Client.send(command);
  const buffer = await streamToBuffer(response.Body);

  const detected = await fileTypeFromBuffer(buffer);
  return detected?.mime ?? null;
}

async function deleteObject(bucket, key) {
  const command = new DeleteObjectCommand({ Bucket: bucket, Key: key });
  await s3Client.send(command);
}

function streamToBuffer(stream) {
  return new Promise((resolve, reject) => {
    const chunks = [];
    stream.on('data', (chunk) => chunks.push(chunk));
    stream.on('error', reject);
    stream.on('end', () => resolve(Buffer.concat(chunks)));
  });
}

// Mime check failed: reject outright, no need to wait on malware_check.
async function rejectFile(dbClient, s3Key) {
  const query = `
    UPDATE project_files
    SET
      mime_type_check = 'FALLIDO',
      status = 'FALLIDO'
    WHERE url = $1
    RETURNING status;
  `;

  const result = await dbClient.query(query, [s3Key]);
  return result.rows[0];
}

// Mime check passed: set it, and atomically promote the overall file
// status to APPROVED only if malware_check has already passed. This is
// one indivisible UPDATE, so there is no read-then-write race against
// the malware validation Lambda running concurrently.
async function markMimeCheckPassed(dbClient, s3Key) {
  const query = `
    UPDATE project_files
    SET
      mime_type_check = 'PASADO',
      status = CASE
        WHEN malware_check = 'PASADO' THEN 'REVISION'
        ELSE status
      END
    WHERE url = $1
    RETURNING status;
  `;

  const result = await dbClient.query(query, [s3Key]);
  return result.rows[0];
}