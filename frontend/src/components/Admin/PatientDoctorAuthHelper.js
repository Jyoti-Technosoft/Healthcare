import { registerPatientApi } from "../Api";
import Cookies from 'js-cookie';
import { toast } from 'react-toastify';

export async function handlePatientRegistration(name, contact, email, dateOfBirth, gender, age, weight, height, address, navigate) {
    try {
        const token = Cookies.get('authToken');
        if (!token) {
            navigate('/login');
            return;
        }
        const userData = {
            name,
            contact,
            email,
            dateOfBirth,
            gender,
            age,
            weight,
            height,
            address,
        };
        await registerPatientApi(userData, token);
        toast.success("Patient registered successfully");
    } catch (err) {
        toast.error("Registration failed! Please try again.");
    }
}