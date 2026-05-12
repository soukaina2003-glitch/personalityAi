from datetime import datetime

from pydantic import BaseModel, EmailStr, Field


class UserCreate(BaseModel):
    name: str = Field(min_length=1)
    email: EmailStr
    password: str = Field(min_length=1)
    latitude: float = 0
    longitude: float = 0


class LoginRequest(BaseModel):
    email: EmailStr
    password: str


class LocationUpdate(BaseModel):
    latitude: float
    longitude: float


class UserResponse(BaseModel):
    id: int
    name: str
    email: EmailStr
    role: str
    latitude: float
    longitude: float
    registration_date: datetime | None = None

    model_config = {"from_attributes": True}


class LoginResponse(BaseModel):
    user: UserResponse


class QuestionCreate(BaseModel):
    text: str = Field(min_length=1)
    is_extravert: bool
    image_name: str = "ic_personality"


class QuestionResponse(BaseModel):
    id: int
    text: str
    is_extravert: bool
    image_name: str


class ResultCreate(BaseModel):
    user_id: int
    quiz_score: int = Field(ge=0)
    personality_type: str
    scan_result: str
    final_summary: str | None = None


class ResultResponse(BaseModel):
    id: int
    user_id: int
    quiz_score: int
    personality_type: str
    scan_result: str
    final_summary: str
    timestamp: datetime | None = None

    model_config = {"from_attributes": True}


class UserProfileResponse(BaseModel):
    user: UserResponse
    latest_result: ResultResponse | None = None
