# Quick Setup Guide

## Environment Variables Setup

This project uses `.env` file for sensitive configuration. Follow these steps:

### 1. Copy the Example File

```bash
cp .env.example .env
```

### 2. Generate JWT Secret

```bash
# Linux/Mac/Git Bash
openssl rand -base64 64

# Windows PowerShell
[Convert]::ToBase64String((1..64 | ForEach-Object { Get-Random -Maximum 256 }))
```

Copy the output and paste it as your `JWT_SECRET` in `.env`

### 3. Configure Gmail for Password Reset

1. Enable 2-Step Verification in your Google Account
2. Go to: [Google Account → Security → App Passwords](https://myaccount.google.com/apppasswords)
3. Generate a new app password for "Mail"
4. Use the 16-character password in `MAIL_PASSWORD`

### 4. Setup GitHub OAuth (Optional)

1. Go to [GitHub Developer Settings](https://github.com/settings/developers)
2. Click "New OAuth App"
3. Fill in details:
   - **Application name**: ZeroKnow Local
   - **Homepage URL**: `http://localhost:8080`
   - **Authorization callback URL**: `http://localhost:8080/login/oauth2/code/github`
4. Copy Client ID and Client Secret to `.env`

### 5. Setup Google OAuth (Optional)

1. Go to [Google Cloud Console](https://console.cloud.google.com/)
2. Create a new project (or select existing)
3. Enable "Google+ API"
4. Go to "Credentials" → "Create Credentials" → "OAuth 2.0 Client ID"
5. Configure OAuth consent screen
6. Add authorized redirect URI: `http://localhost:8080/login/oauth2/code/google`
7. Copy Client ID and Client Secret to `.env`

### 6. Database Setup

**For MySQL:**

```sql
CREATE DATABASE zeroknow;
CREATE USER 'your_user'@'localhost' IDENTIFIED BY 'your_password';
GRANT ALL PRIVILEGES ON zeroknow.* TO 'your_user'@'localhost';
FLUSH PRIVILEGES;
```

Update `.env`:

```env
DB_URL=jdbc:mysql://localhost:3306/zeroknow
DB_USERNAME=your_user
DB_PASSWORD=your_password
```

**For PostgreSQL:**

```sql
CREATE DATABASE zeroknow;
CREATE USER your_user WITH PASSWORD 'your_password';
GRANT ALL PRIVILEGES ON DATABASE zeroknow TO your_user;
```

Update `.env`:

```env
DB_URL=jdbc:postgresql://localhost:5432/zeroknow
DB_USERNAME=your_user
DB_PASSWORD=your_password
```

Also update `application.yaml` driver:

```yaml
spring:
  datasource:
    driver-class-name: org.postgresql.Driver # Change from mysql
```

### 7. Run the Application

```bash
# Backend
mvn clean install
mvn spring-boot:run

# Frontend (in another terminal)
cd client
npm install
npm start
```

### 8. Default Login Credentials

After first run, use these credentials:

**Admin Account:**

- Username: `admin`
- Password: (from your `.env` ADMIN_PASSWORD)

**Test User:**

- Username: `user1`
- Password: `password`
- Note: This account is locked by default (for testing admin features)

## Troubleshooting

### "Environment variable not set" error

- Make sure `.env` file exists in project root
- Check that variable names match exactly (case-sensitive)
- Restart the application after modifying `.env`

### Database connection failed

- Verify database is running: `systemctl status mysql` or `systemctl status postgresql`
- Check credentials in `.env`
- Ensure database exists: `SHOW DATABASES;` (MySQL) or `\l` (PostgreSQL)

### OAuth2 not working

- Verify callback URLs match exactly in provider settings
- Check Client ID and Secret are correct
- Ensure frontend URL is correct in `.env`

### Email not sending

- Use App Password, not regular Gmail password
- Enable "Less secure app access" if using regular password (not recommended)
- Check SMTP settings are correct

## Production Deployment

For production, use environment variables from your hosting platform instead of `.env`:

**Heroku:**

```bash
heroku config:set JWT_SECRET=your_secret
heroku config:set DB_URL=your_db_url
# ... etc
```

**Docker:**

```bash
docker run -e JWT_SECRET=your_secret -e DB_URL=your_db_url ...
```

**AWS/Azure/GCP:**
Use their respective environment variable/secret management services.

## Security Checklist

- [ ] `.env` is in `.gitignore`
- [ ] JWT secret is at least 256 bits (32+ characters base64)
- [ ] Database password is strong
- [ ] Admin password is changed from default
- [ ] Gmail App Password is used (not regular password)
- [ ] OAuth callback URLs use HTTPS in production
- [ ] `.env.example` has no real credentials

---

For detailed documentation, see [README.md](README.md)
