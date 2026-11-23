import { Client } from 'pg';
import { SecretsManagerClient, GetSecretValueCommand } from '@aws-sdk/client-secrets-manager';

async function getCredentials() {
  const secretName = "supabaseDb";

  const secretsClient = new SecretsManagerClient({
    region: "us-east-1",
  });

  try {
    let response = await secretsClient.send(
      new GetSecretValueCommand({
        SecretId: secretName,
        VersionStage: "AWSCURRENT", // VersionStage defaults to AWSCURRENT if unspecified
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

async function getRole(id) {
  const client = await getDbClient();
  const { rows } = await client.query(`SELECT role FROM accounts WHERE id = $1`, [id]);
  return rows[0]?.role ?? null;
}

export const handler = async (event) => {
  const userId = event.request.userAttributes.sub;
  let role;
  
  try {
    role = await getRole(userId);
  } catch (e) {
    console.error(JSON.stringify({
      level: 'ERROR',
      message: `Failed to get ${userId} user role`,
      error: e,
    }));

    role = null;
  }
   
  // Define the overrides structure
  const roleClaim = role ? { role } : {};

  event.response = {
    claimsAndScopeOverrideDetails: {
      idTokenGeneration: {
        claimsToAddOrOverride: roleClaim,
      },
      accessTokenGeneration: {
        claimsToAddOrOverride: roleClaim,
      },
    },
  };

  return event;
};