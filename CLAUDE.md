# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

SmartMailAI generates professional emails from a few inputs (sender, receiver, subject hint, context, tone) using the Google Gemini API. The repo holds two independent projects with no shared build:

- `smart-mail/`: Spring Boot 4 backend (Java 17, Maven wrapper)
- `smart-mail-ui/`: React 19 frontend (Create React App, plain JavaScript)

## Commands

Backend, from `smart-mail/` (use `.\mvnw.cmd` in PowerShell):

```
./mvnw spring-boot:run                                              # port 8080
./mvnw spring-boot:run "-Dspring-boot.run.profiles=local"           # same, plus the H2 console at /h2-console
./mvnw clean package
./mvnw test
./mvnw test -Dtest=SmartMailControllerTest                          # one class
./mvnw test -Dtest=SmartMailControllerTest#returnsGeneratedEmail    # one method
```

Frontend, from `smart-mail-ui/`:

```
npm install
npm start          # port 3000
npm run build      # also reports ESLint problems; there is no separate lint script
npm test           # Jest in watch mode; no tests exist yet
```

## Rules

- V1 is frozen: do not change the existing backend code in `com.smart.mail` outside the `v2` package.
- New backend code goes in `com.smart.mail.v2`.
