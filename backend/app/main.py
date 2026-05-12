import os

from fastapi import Depends, FastAPI, HTTPException, Response, status
from fastapi.middleware.cors import CORSMiddleware
from sqlalchemy import desc, select
from sqlalchemy.exc import IntegrityError
from sqlalchemy.orm import Session

from .database import Base, SessionLocal, engine, get_db
from .models import Question, Result, User
from .schemas import (
    LocationUpdate,
    LoginRequest,
    LoginResponse,
    QuestionCreate,
    QuestionResponse,
    ResultCreate,
    ResultResponse,
    UserCreate,
    UserProfileResponse,
    UserResponse,
)
from .security import hash_password, verify_password
from .seed import seed_database

app = FastAPI(title="AppSoukaina Personality API", version="1.0.0")

origins = [origin.strip() for origin in os.getenv("API_CORS_ORIGINS", "*").split(",")]
app.add_middleware(
    CORSMiddleware,
    allow_origins=origins,
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)


@app.on_event("startup")
def startup() -> None:
    Base.metadata.create_all(bind=engine)
    with SessionLocal() as db:
        seed_database(db)


def serialize_question(question: Question) -> QuestionResponse:
    return QuestionResponse(
        id=question.id,
        text=question.text,
        is_extravert=question.is_extravert == 1,
        image_name=question.image_name,
    )


@app.get("/health")
def health() -> dict[str, str]:
    return {"status": "ok"}


@app.post("/auth/register", response_model=UserResponse, status_code=status.HTTP_201_CREATED)
def register(payload: UserCreate, db: Session = Depends(get_db)) -> User:
    user = User(
        name=payload.name,
        email=str(payload.email),
        password=hash_password(payload.password),
        role="user",
        latitude=payload.latitude,
        longitude=payload.longitude,
    )
    db.add(user)
    try:
        db.commit()
    except IntegrityError as exc:
        db.rollback()
        raise HTTPException(status_code=409, detail="Email already registered") from exc
    db.refresh(user)
    return user


@app.post("/auth/login", response_model=LoginResponse)
def login(payload: LoginRequest, db: Session = Depends(get_db)) -> LoginResponse:
    user = db.scalar(select(User).where(User.email == str(payload.email)))
    if user is None or not verify_password(payload.password, user.password):
        raise HTTPException(status_code=401, detail="Invalid email or password")
    return LoginResponse(user=UserResponse.model_validate(user))


@app.patch("/users/{user_id}/location", response_model=UserResponse)
def update_location(user_id: int, payload: LocationUpdate, db: Session = Depends(get_db)) -> User:
    user = db.get(User, user_id)
    if user is None:
        raise HTTPException(status_code=404, detail="User not found")
    user.latitude = payload.latitude
    user.longitude = payload.longitude
    db.commit()
    db.refresh(user)
    return user


@app.get("/users", response_model=list[UserResponse])
def list_users(db: Session = Depends(get_db), role: str | None = "user") -> list[User]:
    query = select(User).order_by(desc(User.id))
    if role:
        query = query.where(User.role == role)
    return list(db.scalars(query).all())


@app.get("/users/{user_id}/profile", response_model=UserProfileResponse)
def get_user_profile(user_id: int, db: Session = Depends(get_db)) -> UserProfileResponse:
    user = db.get(User, user_id)
    if user is None:
        raise HTTPException(status_code=404, detail="User not found")

    latest_result = db.scalar(
        select(Result).where(Result.user_id == user_id).order_by(desc(Result.id)).limit(1)
    )
    return UserProfileResponse(
        user=UserResponse.model_validate(user),
        latest_result=ResultResponse.model_validate(latest_result) if latest_result else None,
    )


@app.get("/questions", response_model=list[QuestionResponse])
def list_questions(db: Session = Depends(get_db)) -> list[QuestionResponse]:
    questions = db.scalars(select(Question).order_by(Question.id)).all()
    return [serialize_question(question) for question in questions]


@app.post("/questions", response_model=QuestionResponse, status_code=status.HTTP_201_CREATED)
def create_question(payload: QuestionCreate, db: Session = Depends(get_db)) -> QuestionResponse:
    question = Question(
        text=payload.text,
        is_extravert=1 if payload.is_extravert else 0,
        image_name=payload.image_name,
    )
    db.add(question)
    db.commit()
    db.refresh(question)
    return serialize_question(question)


@app.put("/questions/{question_id}", response_model=QuestionResponse)
def update_question(
    question_id: int, payload: QuestionCreate, db: Session = Depends(get_db)
) -> QuestionResponse:
    question = db.get(Question, question_id)
    if question is None:
        raise HTTPException(status_code=404, detail="Question not found")
    question.text = payload.text
    question.is_extravert = 1 if payload.is_extravert else 0
    question.image_name = payload.image_name
    db.commit()
    db.refresh(question)
    return serialize_question(question)


@app.delete("/questions/{question_id}", status_code=status.HTTP_204_NO_CONTENT)
def delete_question(question_id: int, db: Session = Depends(get_db)) -> Response:
    question = db.get(Question, question_id)
    if question is None:
        raise HTTPException(status_code=404, detail="Question not found")
    db.delete(question)
    db.commit()
    return Response(status_code=status.HTTP_204_NO_CONTENT)


@app.post("/results", response_model=ResultResponse, status_code=status.HTTP_201_CREATED)
def create_result(payload: ResultCreate, db: Session = Depends(get_db)) -> Result:
    if db.get(User, payload.user_id) is None:
        raise HTTPException(status_code=404, detail="User not found")

    final_summary = payload.final_summary or (
        f"Profil {payload.personality_type} ({payload.scan_result})"
    )
    result = Result(
        user_id=payload.user_id,
        quiz_score=payload.quiz_score,
        personality_type=payload.personality_type,
        scan_result=payload.scan_result,
        final_summary=final_summary,
    )
    db.add(result)
    db.commit()
    db.refresh(result)
    return result


@app.get("/users/{user_id}/results/latest", response_model=ResultResponse)
def latest_result(user_id: int, db: Session = Depends(get_db)) -> Result:
    result = db.scalar(
        select(Result).where(Result.user_id == user_id).order_by(desc(Result.id)).limit(1)
    )
    if result is None:
        raise HTTPException(status_code=404, detail="Result not found")
    return result
