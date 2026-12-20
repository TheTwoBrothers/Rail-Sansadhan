# 🚆 Rail-Sansadhan

### Smart Train Connection Monitoring & Alert System

Rail-Sansadhan helps passengers check whether they are likely to make a connecting train. Enter your two trains, choose where you are changing, and the application brings train running information and connection-risk assessment together in one place.

## ✨ What you can do

- **Plan a journey:** Enter two train numbers and their journey dates. The app finds stations shared by both trains so you can choose an interchange.
- **Choose your route:** Select your boarding station, interchange station, and final destination.
- **Check train status:** View a train's delay, last reported station, next stop, route progress, and stop list.
- **Monitor a connection:** View both train journeys and the available transfer time, including the time needed to change trains.
- **Understand connection risk:** Get a connection assessment with one of four results: `SAFE`, `AT_RISK`, `CRITICAL`, or `UNKNOWN`.
- **Get alerts:** Enable device/browser notifications so you can be warned when your connection becomes risky (where notification services are configured).
- **Find alternative trains:** Search for later scheduled train options when an active connection is at risk. Availability information is shown when provided by the railway data source.
- **Manage journeys:** View active and earlier journeys, open journey details, and cancel monitoring.

## 🔄 How it works

1. Enter the first and second train numbers with their journey dates.
2. Rail-Sansadhan retrieves train information and finds possible interchange stations.
3. Choose where you board, change trains, and get off.
4. The backend coordinates railway data and sends the journey details to the prediction service.
5. The prediction service compares the expected arrival of the first train with the second train's departure and the required transfer buffer.
6. The application displays the connection assessment and can send an alert when the connection becomes risky.

## 🛠️ Technology

| Part | Technology |
|---|---|
| Frontend | React, TypeScript, Vite |
| Backend | Java 25, Spring Boot |
| Database | PostgreSQL |
| Intelligence service | Python 3.13, FastAPI |
| Railway data | RailCore API |
| Notifications | AWS SNS |
| Containers | Docker, Docker Compose |

## 📁 Project structure

```text
Rail-Sansadhan/
├── backend/          # Java Spring Boot backend
├── frontend/         # React + TypeScript application
├── intelligence/     # FastAPI connection prediction service
├── infrastructure/   # Infrastructure and deployment resources
├── docs/             # Project resources
├── .github/          # GitHub workflows
└── docker-compose.yml
```

## 🚀 Run locally

### Requirements

- Docker and Docker Compose
- Node.js and npm
- A reachable PostgreSQL database
- RailCore API credentials
- AWS SNS configuration for push notifications

### 1. Clone the repository

```bash
git clone https://github.com/TheTwoBrothers/Rail-Sansadhan.git
cd Rail-Sansadhan
```

### 2. Configure environment variables

Create a `.env` file in the project root:

```env
DB_URL=jdbc:postgresql://<db-host>:5432/<database-name>
DB_USERNAME=<database-username>
DB_PASSWORD=<database-password>
RAILCORE_API_KEY=<your-railcore-api-key>
AWS_REGION=ap-south-1
AWS_SNS_PLATFORM_APPLICATION_ARN=<your-sns-platform-application-arn>
```

Use your own database and service credentials. Make sure AWS credentials are available to the backend when using SNS notifications. Keep this file private and do not commit it to GitHub.

### 3. Start the backend and prediction service

```bash
docker compose up --build
```

The backend is available at `http://localhost:8080` and the prediction service at `http://localhost:8000`.

### 4. Start the frontend

Open another terminal:

```bash
cd frontend
npm install
npm run dev
```

Open the local URL printed by Vite (by default, `http://localhost:5173`). The frontend is configured to send `/api` requests to the backend at `http://localhost:8080` by default.

## 🧠 About the prediction service

The current connection assessment uses a rule-based baseline to evaluate the available transfer time and connection risk. A trained machine-learning model is a planned future enhancement when enough suitable historical, labelled data is available.

---

**Rail-Sansadhan** is an independent project and is not an official Indian Railways application. Train information and assessments depend on the availability and freshness of external railway data. Always verify important travel information through official railway channels.
