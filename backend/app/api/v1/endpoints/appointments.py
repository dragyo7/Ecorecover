from fastapi import APIRouter, Depends
from fastapi.encoders import jsonable_encoder

from app.api.v1.dependencies import get_current_user
from app.schemas.appointment import AppointmentCreate
from app.services.appointment_service import AppointmentService

router = APIRouter()


@router.post("/")
def create_appointment(
    request: AppointmentCreate,
    current_user=Depends(get_current_user)
):

    data = jsonable_encoder(
        request,
        exclude_none=True
    )

    return AppointmentService.create(data, current_user.id)


@router.get("/")
def get_appointments(current_user=Depends(get_current_user)):

    return AppointmentService.list(current_user.id)