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

function getRole(email) {
  const evaluadorRegex = /^[^\s@]+@academicos\.udg\.mx$/i;
  const alumnoRegex = /^[^\s@]+@alumnos\.udg\.mx$/i;

  if (evaluadorRegex.test(email)) return "EVALUADOR";

  if (alumnoRegex.test(email)) return "ALUMNO";

  return "USUARIO";
}

export const handler = async (event) => {
  if (event.triggerSource === 'PostConfirmation_ConfirmSignUp') {
    let client;
    try {
      client = await getDbClient();
      const sub = event.request.userAttributes.sub;
      const name = event.request.userAttributes.given_name;
      const lastname = event.request.userAttributes.family_name;
      const email = event.request.userAttributes.email;
      const profilePicture = event.request.userAttributes.picture;
      const role = getRole(email);

      await client.query(
        `INSERT INTO accounts (id, name, lastname, email, profile_picture, role) 
        VALUES ($1, $2, $3, $4, $5, $6)`,
        [sub, name, lastname, email, profilePicture, role]
      );
    } catch (err) {
      console.error(JSON.stringify({
        level: 'ERROR',
        message: 'Failed to insert account after sign-up',
        sub: event.userName,
        email: event.request.userAttributes.email,
        errorCode: err.code,
        errorMessage: err.message,
      }));
    }
    finally {
      if (client) { await client.end(); }
    }
  }
  return event;
};