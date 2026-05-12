# FastAPI Backend

Backend HTTP API for the personality quiz Android app.

## Run locally

```powershell
cd backend
python -m venv .venv
.\.venv\Scripts\Activate.ps1
pip install -r requirements.txt
copy .env.example .env
uvicorn app.main:app --reload --host 0.0.0.0 --port 8000
```

The API will create the required tables and seed:

- admin user: `admin@gmail.com` / `admin123`
- default quiz questions

Open API docs:

- `http://localhost:8000/docs`

Android emulator base URL:

- `http://10.0.2.2:8000`

## Main endpoints

- `GET /health`
- `POST /auth/register`
- `POST /auth/login`
- `PATCH /users/{user_id}/location`
- `GET /users`
- `GET /users/{user_id}/profile`
- `GET /questions`
- `POST /questions`
- `PUT /questions/{question_id}`
- `DELETE /questions/{question_id}`
- `POST /results`
- `GET /users/{user_id}/results/latest`
