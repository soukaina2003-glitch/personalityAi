from sqlalchemy import select
from sqlalchemy.orm import Session

from .models import Question, User
from .security import hash_password

DEFAULT_QUESTIONS = [
    ("Preferez-vous reflechir seul avant de prendre une decision ?", 0, "img_question1_jpg"),
    ("Vous sentez-vous plein d'energie apres avoir socialise ?", 1, "img_question2_jpg"),
    ("Aimez-vous etre au centre de l'attention ?", 1, "img_question3_jpg"),
    ("Preferez-vous les conversations profondes en tete-a-tete ?", 0, "img_question4_jpg"),
    ("Engagez-vous facilement la conversation avec des inconnus ?", 1, "img_question5_jpg"),
    ("Avez-vous besoin de calme pour vous ressourcer ?", 0, "img_question6_jpg"),
    ("Prenez-vous souvent l'initiative dans un groupe ?", 1, "img_question7_jpg"),
    ("Preferez-vous observer avant de participer ?", 0, "img_question8_jpg"),
    ("Vous considerez-vous comme une personne tres enthousiaste ?", 1, "img_question9_jpg"),
    ("Le silence vous semble-t-il confortable ?", 0, "img_question10_jpg"),
    ("Aimez-vous les environnements bruyants et animes ?", 1, "img_question11_jpg"),
]


def seed_database(db: Session) -> None:
    admin = db.scalar(select(User).where(User.email == "admin@gmail.com"))
    if admin is None:
        db.add(
            User(
                name="Admin",
                email="admin@gmail.com",
                password=hash_password("admin123"),
                role="admin",
                latitude=0,
                longitude=0,
            )
        )

    has_questions = db.scalar(select(Question.id).limit(1))
    if has_questions is None:
        db.add_all(
            Question(text=text, is_extravert=is_extravert, image_name=image_name)
            for text, is_extravert, image_name in DEFAULT_QUESTIONS
        )

    db.commit()
