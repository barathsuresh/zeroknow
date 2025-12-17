# ZeroKnow - Secure Notes Application

A full-stack web application for creating, managing, and securing personal notes with advanced authentication features including JWT-based authentication, OAuth2 login (Google/GitHub), and Two-Factor Authentication (2FA).

## 🚀 Features

### Authentication & Security

- **JWT-Based Authentication** - Stateless token-based authentication
- **OAuth2 Social Login** - Login with Google or GitHub
- **Two-Factor Authentication (2FA)** - TOTP-based 2FA using Google Authenticator
- **Password Reset** - Email-based password recovery
- **Role-Based Access Control (RBAC)** - User and Admin roles
- **CORS Protection** - Configured cross-origin resource sharing
- **CSRF Protection** - Cross-site request forgery prevention
- **BCrypt Password Encryption** - Secure password hashing

### User Features

- **Note Management** - Create, read, update, and delete personal notes
- **User Profile** - View and manage account settings
- **2FA Management** - Enable/disable two-factor authentication with QR code
- **Account Security** - Lock status, expiry dates, and credentials management

### Admin Features

- **User Management** - View, update, and manage all users
- **Role Assignment** - Change user roles (USER ↔ ADMIN)
- **Account Control** - Lock/unlock, enable/disable, expire accounts
- **Audit Logs** - Track user activities and note operations

## 🛠️ Tech Stack

### Backend

- **Java 21** - Programming language
- **Spring Boot 3.x** - Application framework
- **Spring Security** - Authentication and authorization
- **Spring Data JPA** - Database access layer
- **JWT (JSON Web Tokens)** - Token-based authentication
- **OAuth2 Client** - Social login integration
- **Google Authenticator** - 2FA implementation
- **Maven** - Build and dependency management
- **PostgreSQL/MySQL** - Database (configurable)

### Frontend

- **React 18** - UI library
- **React Router v6** - Client-side routing
- **React Hook Form** - Form management
- **Tailwind CSS** - Styling framework
- **Material-UI** - UI components
- **Axios** - HTTP client
- **jwt-decode** - JWT token parsing
- **React Hot Toast** - Notification system

## 📋 Prerequisites

- **Java 21** or higher
- **Node.js 18** or higher
- **npm** or **yarn**
- **Maven 3.6+**
- **PostgreSQL/MySQL** database (or use H2 for development)

## 🔧 Installation & Setup

### 1. Clone the Repository

```bash
git clone <repository-url>
cd zeroknow
```

### 2. Backend Setup

#### Configure Environment Variables

**Create a `.env` file** in the project root directory (copy from `.env.example`):

```bash
cp .env.example .env
```

**Edit `.env` file** with your actual credentials:

```env
# Database Configuration
DB_URL=jdbc:mysql://localhost:3306/zeroknow
DB_USERNAME=your_db_username
DB_PASSWORD=your_db_password

# JWT Configuration
JWT_SECRET=your-base64-encoded-jwt-secret-key-min-256-bits
JWT_EXPIRATION_MS=172800000

# Email Configuration
MAIL_HOST=smtp.gmail.com
MAIL_PORT=587
MAIL_USERNAME=your-email@gmail.com
MAIL_PASSWORD=your-gmail-app-password

# OAuth2 - GitHub
GITHUB_CLIENT_ID=your-github-client-id
GITHUB_CLIENT_SECRET=your-github-client-secret

# Frontend URL
FRONTEND_URL=http://localhost:3000

# Admin User
ADMIN_USERNAME=admin
ADMIN_PASSWORD=your-secure-password
```

**⚠️ Security Notes:**

- Never commit `.env` to version control
- Generate JWT secret: `openssl rand -base64 64`
- Use Gmail App Passwords for email
- See `.env.example` for all available options

#### Build and Run Backend

```bash
# Install dependencies
mvn clean install

# Run the application
mvn spring-boot:run
```

Backend will start on `http://localhost:8080`

**Note:** Environment variables from `.env` are automatically loaded using spring-dotenv library.

### 3. Frontend Setup

#### Configure Environment

Create `.env` file in `client/` directory:

```env
REACT_APP_API_URL=http://localhost:8080
```

#### Install Dependencies and Run

```bash
cd client
npm install
npm start
```

Frontend will start on `http://localhost:3000`

## 🔐 Authentication Workflow

### Standard Login (Username/Password)

1. User enters credentials → POST `/api/auth/public/signin`
2. Backend validates and generates JWT token
3. Token contains: username, roles, 2FA status
4. If 2FA enabled → Show 2FA verification form
5. User enters 6-digit code → POST `/api/auth/public/verify-2fa-login`
6. If valid → Login complete, redirect to dashboard

### OAuth2 Login (Google/GitHub)

1. User clicks "Login with Google/GitHub"
2. Redirected to OAuth2 provider
3. User authorizes → Provider redirects back with code
4. Backend exchanges code for user info
5. Creates/finds user in database
6. Generates JWT token with user's 2FA status
7. If 2FA enabled → Redirect to `/verify-2fa-oauth2`
8. User enters 6-digit code → Verify and complete login
9. If 2FA disabled → Direct login

### Two-Factor Authentication Setup

1. Navigate to User Profile
2. Click "Activate 2FA"
3. Backend generates TOTP secret key
4. QR code displayed for scanning
5. Scan with Google Authenticator/Authy
6. Enter verification code
7. 2FA activated for account

## 📡 API Endpoints

### Public Endpoints (No Authentication Required)

```
POST   /api/auth/public/signin              - Login with username/password
POST   /api/auth/public/signup              - Register new user
POST   /api/auth/public/forgot-password     - Request password reset
POST   /api/auth/public/reset-password      - Reset password with token
POST   /api/auth/public/verify-2fa-login    - Verify 2FA code during login
GET    /api/csrf-token                      - Get CSRF token
```

### Authenticated Endpoints

```
GET    /api/auth/user                       - Get current user details
GET    /api/auth/username                   - Get current username
POST   /api/auth/enable-2fa                 - Enable 2FA for user
POST   /api/auth/disable-2fa                - Disable 2FA
POST   /api/auth/verify-2fa                 - Verify 2FA code
GET    /api/auth/user/2fa-status            - Get 2FA status

# Notes
GET    /api/notes                           - Get all user notes
POST   /api/notes                           - Create new note
PUT    /api/notes/{id}                      - Update note
DELETE /api/notes/{id}                      - Delete note
```

### Admin Only Endpoints

```
GET    /api/admin/getusers                  - Get all users
GET    /api/admin/user/{id}                 - Get user by ID
PUT    /api/admin/update-role               - Update user role
PUT    /api/admin/update-lock-status        - Lock/unlock account
PUT    /api/admin/update-expiry-status      - Set account expiration
PUT    /api/admin/update-enabled-status     - Enable/disable account
PUT    /api/admin/update-credentials-expiry - Expire password
GET    /api/admin/roles                     - Get all roles
```

## 🔒 Security Features

### Spring Security Configuration

- **Filter Chain**: CustomLoggingFilter → AuthTokenFilter → UsernamePasswordAuthenticationFilter
- **JWT Validation**: Every request validated via AuthTokenFilter
- **CORS**: Configured to allow requests from frontend origin
- **CSRF**: Enabled with cookie-based token repository
- **Password Encoding**: BCrypt with strength 10

### JWT Token Structure

```json
{
  "sub": "username",
  "roles": "ROLE_USER,ROLE_ADMIN",
  "is2faEnabled": true,
  "iat": 1702736400,
  "exp": 1702908800
}
```

### Account Security Flags

- `accountNonLocked` - Account not locked by admin
- `accountNonExpired` - Account not expired
- `credentialsNonExpired` - Password not expired
- `enabled` - Account is active

## 📁 Project Structure

```
zeroknow/
├── client/                          # React frontend
│   ├── public/
│   └── src/
│       ├── components/
│       │   ├── Auth/               # Authentication components
│       │   ├── Notes/              # Note management
│       │   ├── AuditLogs/          # Admin audit logs
│       │   └── ...
│       ├── services/
│       │   └── api.js              # Axios API configuration
│       ├── store/
│       │   └── ContextApi.js       # Global state management
│       └── utils/
│
├── src/main/java/com/dedsec/zeroknow/
│   ├── config/                     # Configuration classes
│   │   └── OAuth2LoginSuccessHandler.java
│   ├── controller/                 # REST controllers
│   │   ├── AuthController.java
│   │   ├── NoteController.java
│   │   └── AdminController.java
│   ├── dto/                        # Data Transfer Objects
│   ├── model/                      # JPA entities
│   │   ├── User.java
│   │   ├── Role.java
│   │   └── Note.java
│   ├── repository/                 # JPA repositories
│   ├── security/                   # Security configuration
│   │   ├── SecurityConfiguration.java
│   │   ├── WebConfig.java
│   │   ├── filters/
│   │   │   ├── AuthTokenFilter.java
│   │   │   └── CustomLoggingFilter.java
│   │   ├── jwt/
│   │   │   ├── JwtUtils.java
│   │   │   └── AuthEntryPointJwt.java
│   │   └── services/
│   │       ├── UserDetailsServiceImpl.java
│   │       └── UserPrincipal.java
│   ├── services/                   # Business logic
│   │   └── impl/
│   └── utils/                      # Utility classes
│
├── src/main/resources/
│   ├── application.yaml            # Application configuration
│   └── static/
│
├── pom.xml                         # Maven dependencies
└── README.md
```

## 🧪 Testing

### Test Credentials (Created on startup)

**Regular User:**

- Username: `user1`
- Password: `password`
- Status: Account locked (for testing)

**Admin User:**

- Username: `admin`
- Password: `adminPass`
- Status: Active

### Testing 2FA

1. Login as admin
2. Go to Profile
3. Enable 2FA and scan QR code
4. Logout and login again
5. Enter 6-digit code from authenticator app

## 🚀 Deployment

### Backend Deployment

```bash
# Build JAR file
mvn clean package

# Run JAR
java -jar target/zeroknow-0.0.1-SNAPSHOT.jar
```

### Frontend Deployment

```bash
cd client
npm run build
# Serve the build/ folder with nginx, Apache, or any static server
```

### Environment Variables (Production)

- Update `application.yaml` with production database credentials
- Set strong JWT secret key
- Configure production OAuth2 credentials
- Update `frontend.url` to production domain
- Update `REACT_APP_API_URL` in frontend

## 🐛 Troubleshooting

### 2FA Not Working

- **Issue**: 2FA form not showing after login
- **Fix**: Check JWT token contains `is2faEnabled: true` claim
- **Verify**: Use jwt.io to decode token

### OAuth2 Login Fails

- **Issue**: OAuth2 redirect fails
- **Check**: OAuth2 credentials in `application.yaml`
- **Verify**: Callback URLs registered with Google/GitHub

### CORS Errors

- **Issue**: Frontend can't reach backend
- **Fix**: Update `frontend.url` in `application.yaml`
- **Verify**: CORS configuration in `WebConfig.java`

### JWT Token Expired

- **Issue**: Token expires too quickly
- **Fix**: Increase `jwtExpirationMs` in `application.yaml`
- **Default**: 2 days (172800000 ms)
