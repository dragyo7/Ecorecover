from app.core.supabase import supabase


class AppointmentService:

    @staticmethod
    def create(data: dict, user_id: str):

        # Owner comes from the verified token, never from the request body
        data["user_id"] = user_id

        response = (
            supabase
            .table("appointments")
            .insert(data)
            .execute()
        )

        return {
            "success": True,
            "message": "Appointment booked successfully",
            "data": response.data
        }

    @staticmethod
    def list(user_id: str):

        response = (
            supabase
            .table("appointments")
            .select("*")
            .eq("user_id", user_id)
            .order("created_at", desc=True)
            .execute()
        )

        return {
            "success": True,
            "data": response.data
        }