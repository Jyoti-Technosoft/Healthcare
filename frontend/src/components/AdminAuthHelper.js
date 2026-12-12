import Cookies from 'js-cookie';
import { loginAdminApi, registerUserApi } from './Api';

export async function handleAdminLogin(email, password, navigate, setLoginError) {
    try {
        const userData = {
            email: email,
            password: password,
        };
        const response = await loginAdminApi(userData);
        const now = new Date();
        now.setTime(now.getTime() + (60 * 60 * 1000));
        const isHttps = window.location.protocol === 'https:';
        const cookieOptions = {
            expires: now,
            sameSite: 'lax',
            secure: isHttps,
        };

        const authTokenFromResponse = response.token;
        const userEmail = response.email;
        const userId = response.userId;
        const role = response.role;

        if (authTokenFromResponse) {
            Cookies.set('authToken', authTokenFromResponse, cookieOptions);
        }
        if (userEmail) {
            Cookies.set('email', userEmail, cookieOptions);
        }
        if (role) {
            Cookies.set('role', role, cookieOptions);
        }
        if (userId) {
            Cookies.set('userId', userId, cookieOptions);
            navigate('/dashboard', { state: { Email: email } });
        } else {
            setLoginError("Login failed. Please try again later.");
        }
    } catch (err) {
        setLoginError("Invalid username or password. Please try again.");
    }
}

export async function handleAdminRegistration(email, password, navigate, setRegistrationError) {
    try {
        const userData = {
            email,
            password,
        };
        await registerUserApi(userData);
        navigate('/login');
    } catch (err) {
        setRegistrationError("Registration failed! Please try again.");
    }
}
