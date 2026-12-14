import axios from 'axios';
import Cookies from 'js-cookie';

const API_BASE_URL = process.env.REACT_APP_API_BASE_URL || 'http://localhost:8082';

const apiClient = axios.create({
    baseURL: API_BASE_URL,
});

const PUBLIC_PATHS = [
    '/superAdmin/loginAdmin',
    '/superAdmin/forgotPassword/',
    '/superAdmin/public/',
    '/superAdmin/getDoctors',
    '/superAdmin/getAllDoctorsWithImages',
    '/auth/registerPatient',
];

apiClient.interceptors.request.use((config) => {
    const reqUrl = config.url || '';
    const isPublic = PUBLIC_PATHS.some((prefix) => reqUrl.startsWith(prefix));
    if (isPublic) {
        return config;
    }
    const cookieToken = Cookies.get('authToken');
    const existingAuth = config.headers?.Authorization;
    if ((!existingAuth || existingAuth === 'Bearer undefined' || existingAuth === 'Bearer null') && cookieToken) {
        config.headers = config.headers || {};
        config.headers.Authorization = `Bearer ${cookieToken}`;
    }
    return config;
});

function authHeaders(tokenOverride) {
    const authToken = tokenOverride || Cookies.get('authToken');
    return authToken ? { Authorization: `Bearer ${authToken}` } : {};
}

export async function loginAdminApi(userData) {
    const response = await apiClient.post('/superAdmin/loginAdmin', userData);
    return response.data;
}

export async function registerUserApi(userData, token) {
    const response = await apiClient.post('/superAdmin/auth/registerUsers', userData, {
        headers: authHeaders(token),
    });
    return response.data;
}

export async function getAdminApi(userId, token) {
    const response = await apiClient.get(`/superAdmin/getAdmin/${userId}`, {
        headers: authHeaders(token),
    });
    return response.data;
}

export async function getReceptionistApi(userId, token) {
    const response = await apiClient.get(`/superAdmin/getReceptionist/${userId}`, {
        headers: authHeaders(token),
    });
    return response.data;
}

export async function getPatientApi(userId, token) {
    const response = await apiClient.get(`/superAdmin/getPatient/${userId}`, {
        headers: authHeaders(token),
    });
    return response.data;
}

export async function getDoctorsWithIdApi(userId, token) {
    const response = await apiClient.get(`/doctor/auth/getDoctor/${userId}`, {
        headers: authHeaders(token),
    });
    return response.data;
}

export async function registerDoctorApi(userData, doctorImageData, token) {
    const formData = new FormData();
    formData.append('userDTOString', JSON.stringify(userData));
    formData.append('image', doctorImageData);

    const response = await apiClient.post('/superAdmin/auth/registerDoctors', formData, {
        headers: {
            ...authHeaders(token),
            'Content-Type': 'multipart/form-data',
        },
    });
    return response.data;
}

export async function getDoctorsApi() {
    const response = await apiClient.get('/superAdmin/getAllDoctorsWithImages');
    return response.data;
}

export async function updateReceptionistProfileApi(userId, email, currentPassword, password, name, contact, gender, dateOfBirth, address, age, navigate) {
    const activeToken = Cookies.get('authToken');
    if (!activeToken) {
        if (navigate) navigate('/login');
        return;
    }
    const userData = {
        email,
        currentPassword,
        password,
        name,
        contact,
        gender,
        dateOfBirth,
        address,
        age,
    };

    const response = await apiClient.put(`/receptionist/auth/updateReceptionistProfile/${userId}`, userData, {
        headers: authHeaders(activeToken),
    });
    return response.data;
}

export async function updatePatientProfileApi(
    patientId, email, currentPassword, password, name, contact, gender, dateOfBirth, address, age, weight, height, extraFields = {}
) {
    const activeToken = Cookies.get('authToken');
    const userData = {
        email,
        currentPassword,
        password,
        name,
        contact,
        gender,
        dateOfBirth,
        address,
        age,
        weight,
        height,
        bloodGroup: extraFields.bloodGroup,
        allergies: extraFields.allergies,
        chronicConditions: extraFields.chronicConditions,
    };

    const response = await apiClient.put(`/patient/auth/updatePatientProfile/${patientId}`, userData, {
        headers: authHeaders(activeToken),
    });
    return response.data;
}

export async function updateDoctorProfileApi(
    userId, email, currentPassword, password, name, contact, gender, dateOfBirth, address, age,
    qualification, designation, specialities, department, morningTiming, eveningTiming, visitingDays, navigate
) {
    const activeToken = Cookies.get('authToken');
    if (!activeToken) {
        if (navigate) navigate('/login');
        return;
    }
    const userData = {
        email,
        currentPassword,
        password,
        name,
        contact,
        gender,
        dateOfBirth,
        address,
        age,
        qualification,
        designation,
        specialities,
        department,
        morningTiming,
        eveningTiming,
        visitingDays,
    };

    const response = await apiClient.put(`/doctor/auth/updateDoctorProfile/${userId}`, userData, {
        headers: authHeaders(activeToken),
    });
    return response.data;
}

export async function registerPatientApi(userData, token) {
    const response = await apiClient.post('/superAdmin/auth/registerPatient', userData, {
        headers: authHeaders(token),
    });
    return response.data;
}

export async function getSearchPatientsApi(query, token) {
    try {

        const response = await axios.get(`${API_BASE_URL}/receptionist/auth/searchPatient?query=${query}`, {
            headers: {
                Authorization: `Bearer ${token}`,
            },
        });
        return response.data;
    } catch (error) {
        throw error;
    }
}
export async function getAllPatientsApi(token) {
    try {

        const response = await axios.get(`${API_BASE_URL}/receptionist/auth/allPatientsList`, {
            headers: {
                Authorization: `Bearer ${token}`,
            },
        });
        return response.data;
    } catch (error) {
        throw error;
    }
}

export async function getAvailableSlots(doctorId, date, token) {
    try {


        const response = await axios.get(`${API_BASE_URL}/receptionist/auth/availableSlots`, {
            params: {
                doctorId,
                date: new Date(date).toISOString().split('T')[0]
            },
            headers: {
                Authorization: `Bearer ${token}`,
            },
        });
        return response.data;
    } catch (error) {
        throw error;
    }
}


export async function bookAppointmentApi(doctorId, patientId, appointmentDate, appointmentTime, token) {
    try {
        const userData = {
            doctorId,
            patientId,
            appointmentDate,
            appointmentTime,

        }

        const response = await axios.post(`${API_BASE_URL}/receptionist/auth/bookAppointment`,userData,{
            headers: {
                Authorization: `Bearer ${token}`,
            },
        });
        return response.data;
    } catch (error) {
        console.log(error);
        throw error;

    }
}

export async function fetchConsultationChargeApi(patientId, doctorId, date, token) {
    try {
        const response = await axios.get(`${API_BASE_URL}/receptionist/auth/patientConsultationCharge`, {
            params: {
                patientId,
                doctorId,
                date: new Date(date).toISOString().split('T')[0]
            },
            headers: {
                Authorization: `Bearer ${token}`,
            },
        });
        return response.data;
    } catch (error) {
        throw error;
    }
}

export async function getAllAppointmentsApi(doctorId, token) {
    try {

        const response = await axios.get(`${API_BASE_URL}/doctor/auth/new/allAppointments/${doctorId}`,{
            headers: {
                Authorization: `Bearer ${token}`,
            },
        });
        return response.data;
    } catch (error) {
        throw error;
    }
}
export async function getAppointmentWithoutHealthReport(doctorId, token) {
    try {

        const response = await axios.get(`${API_BASE_URL}/doctor/auth/AppointmentWithoutHealthReport/${doctorId}`,{
            headers: {
                Authorization: `Bearer ${token}`,
            },
        });
        return response.data;
    } catch (error) {
        throw error;
    }
}
export async function getAppointmentByUserId(userId, token) {
    try {

        const response = await axios.get(`${API_BASE_URL}/receptionist/auth/getAppointments/${userId}`,{
            headers: {
                Authorization: `Bearer ${token}`,
            },
        });
        return response.data;
    } catch (error) {
        throw error;
    }
}
export async function getAllAppointments(token) {
    try {

        const response = await axios.get(`${API_BASE_URL}/receptionist/auth/getAppointments`,{
            headers: {
                Authorization: `Bearer ${token}`,
            },
        });
        return response.data;
    } catch (error) {
        throw error;
    }
}
export async function getAllDoctors(token) {
    try {

        const response = await axios.get(`${API_BASE_URL}/receptionist/auth/getDoctors`, {
            headers: {
                Authorization: `Bearer ${token}`,
            },
        });
        return response.data;
    } catch (error) {
        throw error;
    }
}
export async function getAllHealthreports(token) {
    try {

        const response = await axios.get(`${API_BASE_URL}/doctor/auth/allHealthReport`, {
            headers: {
                Authorization: `Bearer ${token}`,
            },
        });
        return response.data;
    } catch (error) {
        throw error;
    }
}
export async function getHealthreportsByAppointmentId(appointmentId, token) {
    try {

        const response = await axios.get(`${API_BASE_URL}/doctor/auth/healthReport/${appointmentId}`,{
            headers: {
                Authorization: `Bearer ${token}`,
            },
        });
        return response.data;
    } catch (error) {
        throw error;
    }
}
export async function submitConsultationReport(appointmentId, data, token) {
    try {

        const response = await axios.post(`${API_BASE_URL}/doctor/auth/healthReport/${appointmentId}`,data,{
            headers: {
                Authorization: `Bearer ${token}`,
            },
        });
        return response.data;
    } catch (error) {
        throw error;
    }
}
export async function getPatientsListForDoctor(doctorId, token) {
    try {

        const response = await axios.get(`${API_BASE_URL}/doctor/auth/patients/${doctorId}`,{
            headers: {
                Authorization: `Bearer ${token}`,
            },
        });
        return response.data;
    } catch (error) {
        throw error;
    }
}
export async function getAllAppointmentsForPatient(patientId, token) {
    try {

        const response = await axios.get(`${API_BASE_URL}/patient/auth/new/allAppointments/${patientId}`,{
            headers: {
                Authorization: `Bearer ${token}`,
            },
        });
        return response.data;
    } catch (error) {
        throw error;
    }
}

export async function getAllUsers(token) {
    try {
        const response = await axios.get(`${API_BASE_URL}/superAdmin/auth/getUsers`, {
            headers: {
                Authorization: `Bearer ${token}`,
            },
        });
        return response.data;
    } catch (error) {
        throw error;
    }
}
export async function updatePatientArrive(appointmentIds, token) {
    const appointmentIdsParam = appointmentIds.join(',');
    const response = await apiClient.put(`/receptionist/auth/todayAppointment?appointmentIds=${appointmentIdsParam}`, null, {
        headers: authHeaders(token),
    });
    return response.data;
}

export async function updateAppointmentStatusApi(appointmentId, arrive, token) {
    const response = await apiClient.put(`/receptionist/auth/updateAppointmentStatus/${appointmentId}`, null, {
        params: { arrive },
        headers: authHeaders(token),
    });
    return response.data;
}
export async function doctorLeaveRequest(fromDate, toDate, fromTime, toTime, reason, doctorId, token) {
    try {
        const userData = {
            fromDate,
            toDate,
            fromTime,
            toTime,
            reason,
        }
        const response = await axios.post(`${API_BASE_URL}/doctor/auth/doctorLeaveRequest/${doctorId}`,userData,{
            headers: {
                Authorization: `Bearer ${token}`,
            },
        });
        return response.data;
    } catch (error) {
        throw error;
    }
}

export async function getDoctorLeaveRequest(doctorId, token) {
    try {
        const response = await axios.get(`${API_BASE_URL}/doctor/auth/getDoctorLeaveRequest/${doctorId}`,{
            headers: {
                Authorization: `Bearer ${token}`,
            },
        });
        return response.data;
    } catch (error) {
        throw error;
    }
}
export async function getAllDoctorsLeaveRequest(token) {
    try {
        const response = await axios.get(`${API_BASE_URL}/receptionist/auth/getAllDoctorsLeaveRequest`, {
            headers: {
                Authorization: `Bearer ${token}`,
            },
        });
        return response.data;
    } catch (error) {
        throw error;
    }
}
export async function sendOTP(emailId) {
    try {
        const response = await axios.post(`${API_BASE_URL}/superAdmin/forgotPassword/SendOTP/${emailId}`);
        return response.data;
    } catch (error) {
        throw error;
    }
}
export async function verifyOTP(emailId, otp) {
    try {
        const response = await axios.post(`${API_BASE_URL}/superAdmin/forgotPassword/verifyOTP`,null,{
            params: {
                emailId,
                otp
            }
        });
        return response.data;
    } catch (error) {
        throw error;
    }
}
export async function changePassword(emailId, newPassword, otp) {
    try {
        const response = await axios.put(`${API_BASE_URL}/superAdmin/forgotPassword/changePassword`,null,{
            params: {
                emailId,
                newPassword,
                otp
            }
        });
        return response.data;
    } catch (error) {
        throw error;
    }
}

export async function publicRegisterPatientApi(userData) {
    const response = await apiClient.post('/auth/registerPatient', userData);
    return response.data;
}

export async function cancelAppointmentApi(appointmentId, token) {
    const response = await apiClient.put(`/patient/auth/cancelAppointment/${appointmentId}`, null, {
        headers: authHeaders(token),
    });
    return response.data;
}

export async function rescheduleAppointmentApi(appointmentId, appointmentDate, appointmentTime, token) {
    const response = await apiClient.put(`/patient/auth/rescheduleAppointment/${appointmentId}`, {
        appointmentDate,
        appointmentTime,
    }, {
        headers: authHeaders(token),
    });
    return response.data;
}

export async function recordVitalsApi(appointmentId, vitals, token) {
    const response = await apiClient.put(`/receptionist/auth/recordVitals/${appointmentId}`, vitals, {
        headers: authHeaders(token),
    });
    return response.data;
}

function triggerBlobDownload(blobData, filename) {
    const url = window.URL.createObjectURL(new Blob([blobData], { type: 'application/pdf' }));
    const link = document.createElement('a');
    link.href = url;
    link.setAttribute('download', filename);
    document.body.appendChild(link);
    link.click();
    link.remove();
    window.URL.revokeObjectURL(url);
}

export async function downloadHealthReportPdfApi(appointmentId, token) {
    const response = await apiClient.get(`/doctor/auth/healthReport/${appointmentId}/pdf`, {
        headers: authHeaders(token),
        responseType: 'blob',
    });
    triggerBlobDownload(response.data, `AegisHealth-Prescription-APT-${appointmentId}.pdf`);
}

export async function downloadAppointmentReceiptApi(appointmentId, token) {
    const response = await apiClient.get(`/patient/auth/appointment/${appointmentId}/receipt`, {
        headers: authHeaders(token),
        responseType: 'blob',
    });
    triggerBlobDownload(response.data, `AegisHealth-Receipt-APT-${appointmentId}.pdf`);
}

export async function updateUserStatusApi(userId, enabled, token) {
    const response = await apiClient.put(`/superAdmin/auth/users/${userId}/status`, null, {
        params: { enabled },
        headers: authHeaders(token),
    });
    return response.data;
}

export async function getAdminAnalyticsApi(token) {
    const response = await apiClient.get('/superAdmin/auth/analytics', {
        headers: authHeaders(token),
    });
    return response.data;
}

export async function getPublicOpdQueueApi() {
    const response = await apiClient.get('/superAdmin/public/queue');
    return response.data;
}

export async function getAuditLogsApi(token) {
    const response = await apiClient.get('/superAdmin/auth/auditLogs', {
        headers: authHeaders(token),
    });
    return response.data;
}

