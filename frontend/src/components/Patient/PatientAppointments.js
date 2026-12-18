import React, { useEffect, useState, useCallback } from "react";
// REMOVED: import DataTable from "react-data-table-component";
import {
  getAllAppointmentsForPatient,
  getPatientApi,
  getAllHealthreports,
  cancelAppointmentApi,
  rescheduleAppointmentApi,
  getAvailableSlots,
  downloadAppointmentReceiptApi,
} from "../Api";
import Cookies from "js-cookie";
import { ToastContainer, toast } from "react-toastify";
import "react-toastify/dist/ReactToastify.css";
import { dateFormatter, getCurrentDate } from "../Validations";
import PatientHealthreport from "./PatientHealthreport";
import "../../assets/css/Patient/PatientDetail.css";

export default function PatientAppointments() {
  const [appointments, setAppointments] = useState([]);
  const [filteredAppointments, setFilteredAppointments] = useState([]);
  const [patients, setPatients] = useState([]);
  const [healthReport, setHealthReport] = useState([]);

  const [page, setPage] = useState(1);
  const [rowsPerPage, setRowsPerPage] = useState(10);

  const [selectedAppointment, setSelectedAppointment] = useState(null);
  const [showHealthreport, setShowHealthreport] = useState(true);

  const [rescheduleTarget, setRescheduleTarget] = useState(null);
  const [rescheduleDate, setRescheduleDate] = useState(getCurrentDate());
  const [rescheduleSlots, setRescheduleSlots] = useState([]);
  const [rescheduleTime, setRescheduleTime] = useState("");

  const userId = Cookies.get("userId");
  const authToken = Cookies.get("authToken");

  const formatDate = (d) => dateFormatter(d);

  const fetchAll = useCallback(async () => {
    try {
      const patientData = await getPatientApi(userId, authToken);
      setPatients(patientData);

      const appointmentsData = await getAllAppointmentsForPatient(
        patientData.id,
        authToken
      );
      const appointmentsList = Array.isArray(appointmentsData) ? appointmentsData : [];
      setAppointments(appointmentsList);
      setFilteredAppointments(appointmentsList);

      const reports = await getAllHealthreports(authToken);
      setHealthReport(reports || []);
    } catch (err) {
      console.error("Error loading data:", err);
    }
  }, [userId, authToken]);

  useEffect(() => {
    fetchAll();
  }, [fetchAll]);

  const handleSearch = (e) => {
    const value = e.target.value.toLowerCase();
    const filtered = appointments.filter((a) =>
      a.id.toString().toLowerCase().includes(value)
    );
    setFilteredAppointments(filtered);
    setPage(1);
  };

  const totalPages = Math.ceil(filteredAppointments.length / rowsPerPage);
  const startIndex = (page - 1) * rowsPerPage;
  const endIndex = startIndex + rowsPerPage;
  const displayedData = filteredAppointments.slice(startIndex, endIndex);

  const viewReport = (appointment) => {
    setSelectedAppointment(appointment);
    setShowHealthreport(false);
  };

  const handleCancelAppointment = async (apptId) => {
    if (!window.confirm(`Cancel appointment #APT-${apptId}?`)) return;
    try {
      await cancelAppointmentApi(apptId, authToken);
      toast.success(`Appointment #APT-${apptId} cancelled`);
      fetchAll();
    } catch (err) {
      const msg = err?.response?.data?.message || "Could not cancel appointment";
      toast.error(msg);
    }
  };

  const openRescheduleModal = async (appt) => {
    const initialDate = appt.appointmentDate >= getCurrentDate() ? appt.appointmentDate : getCurrentDate();
    setRescheduleTarget(appt);
    setRescheduleDate(initialDate);
    setRescheduleTime("");
    try {
      const slotsObj = await getAvailableSlots(appt.doctor?.id, initialDate, authToken);
      setRescheduleSlots(Object.entries(slotsObj || {}));
    } catch {
      setRescheduleSlots([]);
    }
  };

  const handleRescheduleDateChange = async (newDate) => {
    setRescheduleDate(newDate);
    setRescheduleTime("");
    if (!rescheduleTarget?.doctor?.id) return;
    try {
      const slotsObj = await getAvailableSlots(rescheduleTarget.doctor.id, newDate, authToken);
      setRescheduleSlots(Object.entries(slotsObj || {}));
    } catch {
      setRescheduleSlots([]);
    }
  };

  const submitReschedule = async () => {
    if (!rescheduleTarget || !rescheduleDate || !rescheduleTime) {
      toast.warn("Please select both a date and time slot.");
      return;
    }
    try {
      await rescheduleAppointmentApi(rescheduleTarget.id, rescheduleDate, rescheduleTime, authToken);
      toast.success(`Appointment #APT-${rescheduleTarget.id} rescheduled`);
      setRescheduleTarget(null);
      fetchAll();
    } catch (err) {
      const msg = err?.response?.data?.message || "Failed to reschedule appointment";
      toast.error(msg);
    }
  };

  const handleDownloadReceipt = async (apptId) => {
    try {
      await downloadAppointmentReceiptApi(apptId, authToken);
    } catch {
      toast.error("Failed to download receipt PDF");
    }
  };

  return showHealthreport ? (
    <div className="patient-app-container">
      <ToastContainer position="top-right" autoClose={2500} />
      <div className="app-card">
        {/* Patient Info Section */}
        <div className="p-4 mb-4 rounded-3 border bg-light">
          <div className="d-flex align-items-center justify-content-between mb-3 pb-2 border-bottom">
            <div className="d-flex align-items-center gap-2">
              <span className="material-symbols-outlined text-primary" style={{ fontSize: "24px" }}>person</span>
              <h4 className="mb-0 fw-bold text-dark">{patients.name || "Patient Record"}</h4>
            </div>
            <span className="badge bg-primary-subtle text-primary border border-primary-subtle px-3 py-1.5 rounded-pill">
              Patient ID: #{patients.id}
            </span>
          </div>

          <div className="row g-3">
            <div className="col-md-3 col-6">
              <small className="text-secondary d-block">Contact Phone</small>
              <strong className="text-dark">{patients.contact || "-"}</strong>
            </div>
            <div className="col-md-3 col-6">
              <small className="text-secondary d-block">Gender</small>
              <strong className="text-dark text-capitalize">{patients.gender || "-"}</strong>
            </div>
            <div className="col-md-3 col-6">
              <small className="text-secondary d-block">Age</small>
              <strong className="text-dark">{patients.age ? `${patients.age} Years` : "-"}</strong>
            </div>
            <div className="col-md-3 col-6">
              <small className="text-secondary d-block">Total Consultations</small>
              <strong className="text-dark">{appointments.length} Visits</strong>
            </div>
          </div>
        </div>

        {/* Header + Search */}
        <div className="d-flex flex-column flex-md-row justify-content-between align-items-md-center gap-2 mb-3">
          <div>
            <div className="d-inline-flex align-items-center gap-1.5 text-primary fw-bold text-uppercase mb-1" style={{ fontSize: "11px", letterSpacing: "1px" }}>
              <span className="material-symbols-outlined" style={{ fontSize: "16px" }}>history</span>
              Encounter History
            </div>
            <h3 className="fw-bold text-dark mb-0" style={{ fontSize: "20px" }}>Medical Appointments Timeline</h3>
          </div>

          <div className="search-box">
            <input
              type="text"
              placeholder="Search by Appointment ID..."
              onChange={handleSearch}
            />
            <span className="material-symbols-outlined search-icon" style={{ fontSize: "18px" }}>search</span>
          </div>
        </div>

        {/* --- STANDARD HTML TABLE (Replaces DataTable) --- */}
        <div className="table-responsive mt-3">
          <table className="patient-table">
            <thead>
              <tr>
                <th>Appointment Ref</th>
                <th>Scheduled Date</th>
                <th>Consultation Time</th>
                <th>Fee Tariff</th>
                <th>Status</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              {displayedData.length > 0 ? (
                displayedData.map((row) => {
                  const hasReport = healthReport.some(
                    (r) => r.appointment.id === row.id
                  );
                  const isCancelled = String(row.arrive) === "-1";
                  const isArrived = String(row.arrive) === "1";
                  const statusLabel = hasReport
                    ? "Completed"
                    : isCancelled
                    ? "Cancelled"
                    : isArrived
                    ? "Arrived"
                    : "Scheduled";
                  const statusClass = hasReport
                    ? "bg-success-subtle text-success border-success-subtle"
                    : isCancelled
                    ? "bg-danger-subtle text-danger border-danger-subtle"
                    : isArrived
                    ? "bg-info-subtle text-info border-info-subtle"
                    : "bg-warning-subtle text-dark border-warning-subtle";

                  return (
                    <tr key={row.id}>
                      {/* ID */}
                      <td>
                        <span className="badge font-monospace text-dark bg-light border">
                          #APT-{row.id}
                        </span>
                      </td>

                      {/* Date */}
                      <td>
                        <div className="d-flex align-items-center gap-1.5 text-dark fw-medium">
                          <span className="material-symbols-outlined text-muted" style={{ fontSize: "16px" }}>calendar_today</span>
                          {formatDate(row.appointmentDate)}
                        </div>
                      </td>

                      {/* Time */}
                      <td>
                        <div className="d-flex align-items-center gap-1.5 text-secondary">
                          <span className="material-symbols-outlined text-muted" style={{ fontSize: "16px" }}>schedule</span>
                          {row.appointmentTime}
                        </div>
                      </td>

                      {/* Charge */}
                      <td>
                        <strong className="text-dark">₹ {row.consultationCharge}</strong>
                      </td>

                      {/* Status */}
                      <td>
                        <span className={`badge border rounded-pill px-2.5 py-1 ${statusClass}`}>
                          {statusLabel}
                        </span>
                      </td>

                      {/* Actions */}
                      <td>
                        <div className="d-flex flex-wrap align-items-center gap-1.5">
                          {hasReport && (
                            <button
                              type="button"
                              className="btn btn-sm btn-outline-primary d-inline-flex align-items-center gap-1 px-2.5 py-1 rounded-pill"
                              onClick={() => viewReport(row)}
                              title="View Health Report"
                            >
                              <span className="material-symbols-outlined" style={{ fontSize: "15px" }}>description</span>
                              <span>Report</span>
                            </button>
                          )}
                          <button
                            type="button"
                            className="btn btn-sm btn-outline-secondary d-inline-flex align-items-center gap-1 px-2.5 py-1 rounded-pill"
                            onClick={() => handleDownloadReceipt(row.id)}
                            title="Download Receipt PDF"
                          >
                            <span className="material-symbols-outlined" style={{ fontSize: "15px" }}>receipt_long</span>
                            <span>Receipt</span>
                          </button>
                          {!hasReport && !isCancelled && (
                            <>
                              <button
                                type="button"
                                className="btn btn-sm btn-outline-info d-inline-flex align-items-center gap-1 px-2.5 py-1 rounded-pill"
                                onClick={() => openRescheduleModal(row)}
                                title="Reschedule Appointment"
                              >
                                <span className="material-symbols-outlined" style={{ fontSize: "15px" }}>event_repeat</span>
                                <span>Reschedule</span>
                              </button>
                              <button
                                type="button"
                                className="btn btn-sm btn-outline-danger d-inline-flex align-items-center gap-1 px-2.5 py-1 rounded-pill"
                                onClick={() => handleCancelAppointment(row.id)}
                                title="Cancel Appointment"
                              >
                                <span className="material-symbols-outlined" style={{ fontSize: "15px" }}>cancel</span>
                                <span>Cancel</span>
                              </button>
                            </>
                          )}
                        </div>
                      </td>
                    </tr>
                  );
                })
              ) : (
                <tr>
                  <td colSpan="6" className="no-data text-center py-4 text-muted">
                    <span className="material-symbols-outlined d-block mb-1 text-muted" style={{ fontSize: "32px", opacity: 0.6 }}>
                      calendar_month
                    </span>
                    No appointments found
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        </div>

        {/* Pagination */}
        <div className="pagination-footer">
          <label>Rows per page:</label>
          <select
            value={rowsPerPage}
            onChange={(e) => {
              setRowsPerPage(Number(e.target.value));
              setPage(1);
            }}
          >
            <option value={10}>10</option>
            <option value={20}>20</option>
            <option value={30}>30</option>
          </select>

          <span>
            {startIndex + 1}-{Math.min(endIndex, filteredAppointments.length)}{" "}
            of {filteredAppointments.length}
          </span>

          <div className="pagination-controls">
            <button onClick={() => setPage(1)} disabled={page === 1}>
              |&lt;
            </button>
            <button
              onClick={() => setPage((p) => Math.max(1, p - 1))}
              disabled={page === 1}
            >
              &lt;
            </button>
            <button
              onClick={() => setPage((p) => Math.min(totalPages, p + 1))}
              disabled={page === totalPages}
            >
              &gt;
            </button>
            <button
              onClick={() => setPage(totalPages)}
              disabled={page === totalPages}
            >
              &gt;|
            </button>
          </div>
        </div>
      </div>

      {rescheduleTarget && (
        <div className="modal show d-block" style={{ backgroundColor: "rgba(15, 23, 42, 0.55)", zIndex: 1055 }}>
          <div className="modal-dialog modal-dialog-centered">
            <div className="modal-content rounded-4 border-0 shadow">
              <div className="modal-header text-white" style={{ backgroundColor: "#006194" }}>
                <h5 className="modal-title fw-bold mb-0">Reschedule Appointment #APT-{rescheduleTarget.id}</h5>
                <button type="button" className="btn-close btn-close-white" onClick={() => setRescheduleTarget(null)} />
              </div>
              <div className="modal-body p-4">
                <div className="mb-3">
                  <label className="form-label fw-semibold">Doctor</label>
                  <input className="form-control" value={rescheduleTarget.doctor?.name || "-"} readOnly />
                </div>
                <div className="mb-3">
                  <label className="form-label fw-semibold">New Date</label>
                  <input
                    type="date"
                    className="form-control"
                    min={getCurrentDate()}
                    value={rescheduleDate}
                    onChange={(e) => handleRescheduleDateChange(e.target.value)}
                  />
                </div>
                <div className="mb-2">
                  <label className="form-label fw-semibold">Available Time Slot</label>
                  <select
                    className="form-select"
                    value={rescheduleTime}
                    onChange={(e) => setRescheduleTime(e.target.value)}
                  >
                    <option value="">Select slot</option>
                    {rescheduleSlots.map(([slot, count]) => (
                      <option key={slot} value={slot} disabled={count <= 0}>
                        {slot} ({count} slots available)
                      </option>
                    ))}
                  </select>
                </div>
              </div>
              <div className="modal-footer">
                <button type="button" className="btn btn-outline-secondary" onClick={() => setRescheduleTarget(null)}>Cancel</button>
                <button type="button" className="btn btn-primary" style={{ backgroundColor: "#006194" }} onClick={submitReschedule}>
                  Confirm Reschedule
                </button>
              </div>
            </div>
          </div>
        </div>
      )}
    </div>
  ) : (
    <PatientHealthreport
      appointment={selectedAppointment}
      patient={patients}
      onBack={() => setShowHealthreport(true)}
    />
  );
}
