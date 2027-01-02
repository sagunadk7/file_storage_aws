# File Storage AWS

A RESTful file-storage service built with Spring Boot. It provides JWT-based authentication, hierarchical folders, storage quotas, trash/restore operations, and direct file uploads and downloads through AWS S3 presigned URLs.

## Features

- User registration, login, profile updates, and JWT authentication
- Root folders and nested folder structures
- Folder rename and move operations
- Presigned S3 uploads and downloads
- Upload status reconciliation and cleanup of expired uploads
- File rename and move operations
- Trash and restore support for folders and files
- Permanent file deletion from both S3 and PostgreSQL
- Per-user storage quota enforcement

## Technology

- Java 21
- Spring Boot 4.2.1
- Spring Web, Spring Security, and Spring Data JPA
- PostgreSQL
- AWS SDK for Java v2
- Amazon S3
- JJWT
- Maven

## API Overview

All endpoints use the `/api/v1` base path. Registration and login are public; every other endpoint requires a Bearer JWT:

```http
Authorization: Bearer <access-token>
```

| Area | Method | Endpoint | Description |
| --- | --- | --- | --- |
| Auth | `POST` | `/api/v1/auth/user/register` | Register a user |
| Auth | `POST` | `/api/v1/auth/user/login` | Authenticate and receive a JWT |
| Auth | `POST` | `/api/v1/auth/user/update` | Update username, email, or password |
| Auth | `GET` | `/api/v1/auth/user/me` | Get the current user profile |
| Folders | `POST` | `/api/v1/folders` | Create a root or nested folder |
| Folders | `GET` | `/api/v1/folders/root` | List root folders |
| Folders | `GET` | `/api/v1/folders/{folderId}` | Get folder details, subfolders, and files |
| Folders | `PATCH` | `/api/v1/folders/{folderId}` | Rename or move a folder |
| Folders | `DELETE` | `/api/v1/folders/{folderId}/trash` | Move a folder to trash |
| Folders | `PATCH` | `/api/v1/folders/{folderId}/restore` | Restore a folder |
| Files | `POST` | `/api/v1/files/uploads` | Create file metadata and a presigned S3 PUT URL |
| Files | `POST` | `/api/v1/files/uploads/{fileId}/success` | Confirm a completed upload |
| Files | `POST` | `/api/v1/files/uploads/{fileId}/failed` | Report or reconcile a failed upload |
| Files | `GET` | `/api/v1/files/{folderId}/{fileId}/download` | Generate a presigned S3 download URL |
| Files | `PATCH` | `/api/v1/files/{fileId}` | Rename or move a file |
| Files | `DELETE` | `/api/v1/files/{fileId}/trash` | Move a file to trash |
| Files | `PATCH` | `/api/v1/files/{fileId}/restore` | Restore a file |
| Files | `DELETE` | `/api/v1/files/{fileId}/permanent` | Permanently delete a trashed file |

## Prerequisites

- JDK 21 or newer
- PostgreSQL
- An AWS account
- An S3 bucket
- AWS credentials with access to the configured bucket

## Configuration

Create a `.env` file in the project root. It is loaded as an optional properties file and is ignored by Git.

```dotenv
SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/file_storage
SPRING_DATASOURCE_USERNAME=postgres
SPRING_DATASOURCE_PASSWORD=your_database_password

JWT_SECRET_KEY=replace_with_a_long_random_secret
JWT_ACCESS_TOKEN_EXPIRATION=3600000

CLOUD_AWS_CREDENTIALS_ACCESS_KEY=your_aws_access_key
CLOUD_AWS_CREDENTIALS_SECRET_KEY=your_aws_secret_key
CLOUD_AWS_REGION=us-east-1
AWS_BUCKET_NAME=your-s3-bucket-name
```

`JWT_ACCESS_TOKEN_EXPIRATION` is expressed in milliseconds. Spring JPA is configured with `ddl-auto=update`, so entities can update the PostgreSQL schema when the application starts.

The AWS credentials require permissions for the operations used by the service:

- `s3:PutObject`
- `s3:GetObject`
- `s3:HeadObject`
- `s3:DeleteObject`

If browsers upload directly to S3, configure the bucket's CORS policy to allow the origin used by the client and the `PUT` method.

## Run Locally

1. Create the PostgreSQL database:

   ```sql
   CREATE DATABASE file_storage;
   ```

2. Configure `.env`.

3. Start the application:

   ```bash
   ./mvnw spring-boot:run
   ```

   On Windows:

   ```powershell
   mvnw.cmd spring-boot:run
   ```

The default server URL is `http://localhost:8080`.

## Upload Flow

1. Register or log in to obtain an access token.
2. Create or select a folder.
3. Request an upload URL from `POST /api/v1/files/uploads` with the folder ID, file name, MIME type, and size.
4. Upload the file bytes with HTTP `PUT` to the returned `uploadUrl`.
5. Use the returned `requiredHeaders` and call `POST /api/v1/files/uploads/{fileId}/success`.

Example upload request:

```bash
curl -X POST http://localhost:8080/api/v1/files/uploads \
  -H "Authorization: Bearer $ACCESS_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "folderId": "00000000-0000-0000-0000-000000000000",
    "name": "invoice.pdf",
    "mimeType": "application/pdf",
    "sizeBytes": 102400
  }'
```

The direct S3 upload URL expires after 15 minutes. After receiving a download URL, use it within the 5-minute URL lifetime.

## Example Authentication Requests

Register:

```bash
curl -X POST http://localhost:8080/api/v1/auth/user/register \
  -H "Content-Type: application/json" \
  -d '{
    "username": "example-user",
    "email": "user@example.com",
    "password": "a-strong-password",
    "confirmPassword": "a-strong-password"
  }'
```

Log in:

```bash
curl -X POST http://localhost:8080/api/v1/auth/user/login \
  -H "Content-Type: application/json" \
  -d '{
    "email": "user@example.com",
    "password": "a-strong-password"
  }'
```

## Testing

Run the test suite with:

```bash
./mvnw test
```
