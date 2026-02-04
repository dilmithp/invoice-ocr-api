# Invoice OCR Processing API

A production-ready RESTful API for invoice processing using Google Document AI for OCR and OpenAI GPT-4o for data optimization and expense categorization.

## Features

- **Single Invoice Processing**: Synchronous processing with immediate response
- **Batch Processing**: Asynchronous processing with webhook notifications
- **Automatic Expense Categorization**: AI-powered line item categorization
- **File Deduplication**: SHA-256 hash-based deduplication with caching
- **API Security**: API key authentication with rate limiting
- **Comprehensive Documentation**: OpenAPI/Swagger documentation

## Tech Stack

- **Framework**: Spring Boot 3.2+
- **Database**: PostgreSQL 15+
- **Cache**: Redis 7+
- **OCR**: Google Document AI
- **AI**: OpenAI GPT-4o
- **Storage**: Google Cloud Storage
- **API Docs**: SpringDoc OpenAPI

## Prerequisites

- Java 17+
- Maven 3.9+
- Docker & Docker Compose
- Google Cloud account with Document AI & Cloud Storage enabled
- OpenAI API key

## Quick Start

### 1. Clone and Configure

```bash
# Clone the repository
git clone <repository-url>
cd invoice-ocr-api

# Copy environment template
cp .env.example .env

# Edit .env with your credentials
```

### 2. Set Up Google Cloud Credentials

1. Create a service account with Document AI and Cloud Storage permissions
2. Download the JSON key file
3. Save it to `secrets/gcp-credentials.json`

### 3. Run with Docker Compose

```bash
# Build and start all services
docker-compose up -d

# View logs
docker-compose logs -f app

# Stop services
docker-compose down
```

### 4. Access the API

- **API Base URL**: http://localhost:8080/api/v1
- **Swagger UI**: http://localhost:8080/swagger-ui.html
- **Health Check**: http://localhost:8080/api/v1/health

## API Endpoints

### Single Invoice Processing

```http
POST /api/v1/invoice/process
Content-Type: multipart/form-data

file: <invoice_file>
extract_line_items: true
categorize_items: true
language: en
```

### Batch Processing

```http
POST /api/v1/invoice/batch
Content-Type: multipart/form-data

files: <invoice_files>
callback_url: https://your-callback.com/webhook
webhook_secret: your-secret
```

### Batch Status

```http
GET /api/v1/invoice/batch/{batchId}
```

### Batch Results

```http
GET /api/v1/invoice/batch/{batchId}/results?page=1&per_page=50
```

## Authentication

All API endpoints (except health check and documentation) require an API key:

```http
X-API-Key: your-api-key
```

Or use Bearer token:

```http
Authorization: Bearer your-api-key
```

## Project Structure

```
invoice-ocr-api/
├── src/main/java/com/invoiceocr/
│   ├── config/           # Configuration classes
│   ├── controller/       # REST controllers
│   ├── exception/        # Custom exceptions
│   ├── model/
│   │   ├── dto/          # Request/Response DTOs
│   │   ├── entity/       # JPA entities
│   │   └── enums/        # Enum types
│   ├── repository/       # Spring Data repositories
│   ├── security/         # Security filters
│   ├── service/
│   │   ├── impl/         # Service implementations
│   │   └── interfaces/   # Service interfaces
│   └── worker/           # Async workers
├── src/main/resources/
│   ├── db/migration/     # Flyway migrations
│   └── application*.yml  # Configuration files
├── Dockerfile
└── docker-compose.yml
```

## Development

### Local Development

```bash
# Start dependencies
docker-compose up -d db redis

# Run application
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

### Run Tests

```bash
./mvnw test
```

### Build

```bash
./mvnw clean package -DskipTests
```

## Environment Variables

| Variable | Description | Required |
|----------|-------------|----------|
| `DB_USERNAME` | PostgreSQL username | Yes |
| `DB_PASSWORD` | PostgreSQL password | Yes |
| `GCP_PROJECT_ID` | Google Cloud project ID | Yes |
| `DOCAI_PROCESSOR_NAME` | Document AI processor resource name | Yes |
| `GCS_BUCKET_NAME` | Cloud Storage bucket name | Yes |
| `OPENAI_API_KEY` | OpenAI API key | Yes |
| `SPRING_PROFILES_ACTIVE` | Active Spring profile | No (default: dev) |

## License

Apache 2.0
