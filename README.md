# Secure E-commerce Platform

A comprehensive multi-tenant e-commerce platform built with Spring Boot, featuring JWT authentication, OAuth2 integration, role-based access control, and advanced security features.

## 🚀 Features

### Security Features
- **JWT Authentication**: Secure token-based authentication with refresh tokens
- **OAuth2 Integration**: Support for Google, GitHub, and Facebook login
- **Multi-tenancy**: Isolated tenant environments with database separation
- **Role-based Access Control**: Granular permissions system with 40+ predefined permissions
- **Password Security**: Strong password policies with history tracking
- **Rate Limiting**: Configurable rate limiting for login attempts and API calls
- **Token Blacklisting**: Secure logout with Redis-based token invalidation
- **Security Auditing**: Comprehensive audit logging for all security events

### Application Features
- **User Management**: Complete user lifecycle management
- **Tenant Management**: Multi-tenant architecture with isolation
- **Audit Trail**: Detailed logging of all system activities
- **API Documentation**: RESTful API with comprehensive endpoints
- **Database Migrations**: Flyway-based database versioning
- **Docker Support**: Complete containerization with Docker Compose

## 🏗️ Architecture

```
week9-secure-ecommerce/
├── src/main/java/com/ecommerce/
│   ├── security/                 # Security components
│   │   ├── config/              # Security configurations
│   │   ├── jwt/                 # JWT token management
│   │   ├── oauth2/              # OAuth2 integration
│   │   ├── multitenancy/        # Multi-tenant support
│   │   └── audit/               # Security auditing
│   ├── model/                    # Data models
│   │   ├── entity/              # JPA entities
│   │   ├── enums/               # Enumerations
│   │   └── dto/                # Data transfer objects
│   ├── controller/               # REST controllers
│   ├── service/                  # Business logic
│   └── repository/              # Data access layer
├── src/main/resources/
│   ├── db/migration/            # Database migrations
│   └── application.yml          # Configuration
└── src/test/                    # Test suite
```

## 🛠️ Technology Stack

- **Backend**: Spring Boot 3.x
- **Security**: Spring Security 6.x
- **Database**: PostgreSQL 15
- **Cache**: Redis 7
- **Authentication**: JWT + OAuth2
- **ORM**: Spring Data JPA + Hibernate
- **Migration**: Flyway
- **Containerization**: Docker & Docker Compose
- **Testing**: JUnit 5, Mockito, Spring Test

## 🚀 Quick Start

### Prerequisites
- Java 17+
- Maven 3.8+
- Docker & Docker Compose
- PostgreSQL 15 (if running locally)
- Redis 7 (if running locally)

### Using Docker Compose (Recommended)

1. **Clone the repository**
   ```bash
   git clone <repository-url>
   cd week9-secure-ecommerce
   ```

2. **Set environment variables**
   ```bash
   # Create .env file
   cat > .env << EOF
   JWT_SECRET=your-super-secret-jwt-key-change-in-production-256-bits
   GOOGLE_CLIENT_ID=your-google-client-id
   GOOGLE_CLIENT_SECRET=your-google-client-secret
   GITHUB_CLIENT_ID=your-github-client-id
   GITHUB_CLIENT_SECRET=your-github-client-secret
   ALLOWED_ORIGINS=http://localhost:3000,http://localhost:8080
   EOF
   ```

3. **Start the application**
   ```bash
   docker-compose up -d
   ```

4. **Access the application**
   - API: http://localhost:8080/api
   - Health Check: http://localhost:8080/api/actuator/health

### Running Locally

1. **Start PostgreSQL and Redis**
   ```bash
   docker run -d --name postgres -e POSTGRES_DB=ecommerce_db -e POSTGRES_USER=ecommerce_user -e POSTGRES_PASSWORD=ecommerce_pass -p 5432:5432 postgres:15-alpine
   docker run -d --name redis -p 6379:6379 redis:7-alpine
   ```

2. **Build and run the application**
   ```bash
   mvn clean install
   mvn spring-boot:run
   ```

## 📚 API Documentation

### Authentication Endpoints

#### Login
```http
POST /api/auth/login
Content-Type: application/json

{
  "email": "user@example.com",
  "password": "password123",
  "tenantId": "tenant1"
}
```

#### Refresh Token
```http
POST /api/auth/refresh
Content-Type: application/json

{
  "refreshToken": "your-refresh-token"
}
```

#### Logout
```http
POST /api/auth/logout
Authorization: Bearer your-jwt-token
```

#### Validate Token
```http
GET /api/auth/validate
Authorization: Bearer your-jwt-token
```

### User Management Endpoints

#### Get User Profile
```http
GET /api/users/profile
Authorization: Bearer your-jwt-token
```

#### Update User Profile
```http
PUT /api/users/profile
Authorization: Bearer your-jwt-token
Content-Type: application/json

{
  "name": "Updated Name",
  "imageUrl": "https://example.com/image.jpg"
}
```

### Tenant Management Endpoints

#### Create Tenant
```http
POST /api/tenants
Authorization: Bearer your-jwt-token
Content-Type: application/json

{
  "name": "Tenant Name",
  "domain": "tenant.example.com",
  "maxUsers": 100,
  "storageLimitMb": 1024
}
```

## 🔧 Configuration

### Security Configuration

The application uses the following security configuration:

```yaml
security:
  jwt:
    secret: ${JWT_SECRET}
    access-token-expiration: 900000    # 15 minutes
    refresh-token-expiration: 604800000 # 7 days
  
  rate-limiting:
    login:
      limit: 5
      duration: 300000  # 5 minutes
    api:
      limit: 100
      duration: 60000   # 1 minute
  
  password:
    min-length: 8
    require-uppercase: true
    require-lowercase: true
    require-digits: true
    require-special-chars: true
    history-size: 5
```

### Database Configuration

```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/ecommerce_db
    username: ${DB_USERNAME:ecommerce_user}
    password: ${DB_PASSWORD:ecommerce_pass}
  
  jpa:
    hibernate:
      ddl-auto: validate
    show-sql: false
```

## 🧪 Testing

### Running Tests
```bash
# Run all tests
mvn test

# Run specific test class
mvn test -Dtest=SecurityIntegrationTest

# Run with coverage
mvn test jacoco:report
```

### Test Coverage
- Unit Tests: 85%+ coverage
- Integration Tests: Complete API coverage
- Security Tests: Authentication and authorization scenarios

## 🔒 Security Features

### JWT Implementation
- **Access Tokens**: 15-minute expiration
- **Refresh Tokens**: 7-day expiration
- **Token Blacklisting**: Redis-based invalidation
- **Secure Storage**: HTTP-only cookies for OAuth2

### OAuth2 Providers
- **Google**: Gmail integration
- **GitHub**: Developer authentication
- **Facebook**: Social login support

### Multi-tenancy
- **Data Isolation**: Separate schemas per tenant
- **User Limits**: Configurable user limits per tenant
- **Resource Management**: Storage and bandwidth limits

### Audit Trail
- **Event Logging**: All security events logged
- **User Actions**: Complete user activity tracking
- **System Events**: Configuration and system changes

## 📊 Monitoring

### Health Checks
- Application Health: `/api/actuator/health`
- Database Health: Connection status
- Redis Health: Cache status

### Metrics
- Custom Metrics: Security events, user counts
- Spring Metrics: JVM, HTTP, database
- Prometheus Integration: Export metrics

## 🚀 Deployment

### Production Deployment

1. **Environment Setup**
   ```bash
   export JWT_SECRET=your-production-jwt-secret
   export DB_HOST=your-production-db
   export REDIS_HOST=your-production-redis
   ```

2. **Build Application**
   ```bash
   mvn clean package -Pprod
   ```

3. **Deploy with Docker**
   ```bash
   docker-compose -f docker-compose.prod.yml up -d
   ```

### Security Considerations

- **JWT Secret**: Use a strong, unique secret
- **Database**: Use SSL connections
- **Redis**: Enable authentication
- **Environment Variables**: Never commit secrets
- **HTTPS**: Always use HTTPS in production

## 🤝 Contributing

1. Fork the repository
2. Create a feature branch
3. Make your changes
4. Add tests for new features
5. Submit a pull request

## 📄 License

This project is licensed under the MIT License - see the LICENSE file for details.

## 🆘 Support

For support and questions:
- Create an issue in the repository
- Check the documentation
- Review the test cases for usage examples

## 📈 Roadmap

- [ ] GraphQL API support
- [ ] Real-time notifications
- [ ] Advanced analytics dashboard
- [ ] Mobile app support
- [ ] Advanced rate limiting
- [ ] Machine learning security features
