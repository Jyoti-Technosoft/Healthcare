import React, { useEffect, useState, useRef } from "react";
import ReactDOM from "react-dom";
import Cookies from "js-cookie";
import { useSelector, useDispatch } from "react-redux";
import { getAllAppointments, getAllDoctors, getAllPatientsApi, updateAppointmentStatusApi, recordVitalsApi } from "../Api";
import { ToastContainer, toast } from "react-toastify";
import "react-toastify/dist/ReactToastify.css";
import { dateFormatter } from "../Validations";
import { setActiveTab } from "../../actions/submenuActions";
import "../../assets/css/Receptionist/receptionistDashboard.css";
import { Doughnut } from "react-chartjs-2";
import { Chart as ChartJS, ArcElement, Tooltip, Legend } from "chart.js";
import ProgressBar from "progressbar.js";
import { FontAwesomeIcon } from "@fortawesome/react-fontawesome";
import { faHouseMedical } from "@fortawesome/free-solid-svg-icons";

ChartJS.register(ArcElement, Tooltip, Legend);

/* -------------------------------------------------------------------------- */
/* ROW ACTION MENU                                                            */
/* -------------------------------------------------------------------------- */
function RowActionsMenu({ row, onStatusChange, onOpenVitals }) {
  const [showMenu, setShowMenu] = useState(false);
  const [menuPos, setMenuPos] = useState({ top: 0, left: 0 });
  const btnRef = useRef(null);

  const toggleMenu = (e) => {
    e.stopPropagation();
    if (!btnRef.current) return;
    const rect = btnRef.current.getBoundingClientRect();
    setMenuPos({
      top: rect.bottom + window.scrollY,
      left: rect.left + window.scrollX - 120,
    });
    setShowMenu((prev) => !prev);
  };

  useEffect(() => {
    const onDocClick = () => setShowMenu(false);
    document.addEventListener("click", onDocClick);
    return () => document.removeEventListener("click", onDocClick);
  }, []);

  const handleSelect = (newStatus) => {
    onStatusChange(row.id, newStatus);
    setShowMenu(false);
  };

  return (
    <>
      <button ref={btnRef} className="menu-btn" onClick={toggleMenu}>
        <i className="bi bi-three-dots-vertical" />
      </button>

      {showMenu &&
        ReactDOM.createPortal(
          <ul
            className="status-dropdown"
            style={{
              top: `${menuPos.top}px`,
              left: `${menuPos.left}px`,
            }}
          >
            {[
              { text: "Mark as Arrived", color: "#16a34a", value: "Arrived" },
              { text: "Mark as Pending", color: "#2563eb", value: "Pending" },
              {
                text: "Mark as Cancelled",
                color: "#dc2626",
                value: "Cancelled",
              },
            ].map((item) => (
              <li key={item.text}>
                <button
                  onClick={() => handleSelect(item.value)}
                  style={{ color: item.color }}
                >
                  {item.text}
                </button>
              </li>
            ))}
            <li>
              <button
                onClick={() => {
                  setShowMenu(false);
                  onOpenVitals(row);
                }}
                style={{ color: "#006194" }}
              >
                Record Vitals
              </button>
            </li>
          </ul>,
          document.body
        )}
    </>
  );
}

/* -------------------------------------------------------------------------- */
/* MAIN DASHBOARD PAGE                                                        */
/* -------------------------------------------------------------------------- */
export default function ReceptionistDashboard() {
  const [appointments, setAppointments] = useState([]);
  const [doctors, setDoctors] = useState([]);
  const [patients, setPatients] = useState([]);

  const [page, setPage] = useState(1);
  const rowsPerPage = 4;
  const [vitalsTarget, setVitalsTarget] = useState(null);
  const [vitalsForm, setVitalsForm] = useState({
    bloodPressure: "",
    temperature: "",
    pulseRate: "",
    spo2: "",
    chiefComplaint: "",
  });

  const openVitalsModal = (row) => {
    setVitalsTarget(row);
    setVitalsForm({
      bloodPressure: row.bloodPressure || "",
      temperature: row.temperature || "",
      pulseRate: row.pulseRate || "",
      spo2: row.spo2 || "",
      chiefComplaint: row.chiefComplaint || "",
    });
  };

  const handleSaveVitals = async () => {
    if (!vitalsTarget) return;
    try {
      await recordVitalsApi(vitalsTarget.id, vitalsForm, token);
      setAppointments((prev) =>
        prev.map((a) => (a.id === vitalsTarget.id ? { ...a, ...vitalsForm } : a))
      );
      toast.success(`Vitals recorded for #APT-${vitalsTarget.id}`);
      setVitalsTarget(null);
    } catch {
      toast.error("Failed to record vitals");
    }
  };

  const token = Cookies.get("authToken");
  const dispatch = useDispatch();
  const activeTab = useSelector((state) => state.submenu.activeTab);

  const appointmentsRef = useRef(null);
  const upcomingRef = useRef(null);

  const setMenu = (menu) => {
    if (activeTab !== menu) dispatch(setActiveTab(menu));
  };

  const getAppointmentStatusLabel = (row) => {
    if (row.status) return row.status;
    if (String(row.arrive) === "1") return "Arrived";
    if (String(row.arrive) === "-1") return "Cancelled";
    return "Pending";
  };

  const handleStatusChange = async (rowId, newStatus) => {
    const arriveCode =
      newStatus === "Arrived" ? "1" : newStatus === "Cancelled" ? "-1" : "0";
    try {
      await updateAppointmentStatusApi(rowId, arriveCode, token);
      setAppointments((prev) =>
        prev.map((a) =>
          a.id === rowId ? { ...a, status: newStatus, arrive: arriveCode } : a
        )
      );
      toast.success(`Appointment #${rowId} marked as ${newStatus}`);
    } catch (err) {
      console.error("Failed to update status:", err);
      toast.error("Failed to update appointment status");
    }
  };

  const todaysAppointments = () => {
    const today = new Date().toISOString().slice(0, 10);
    return appointments
      .filter((a) => a.appointmentDate === today)
      .sort((a, b) =>
        (a.appointmentTime || "").localeCompare(b.appointmentTime || "")
      );
  };

  const countTodaysAppointments = () => todaysAppointments().length;

  const upcomingAppointments = appointments
    .filter((a) => {
      const appt = new Date(a.appointmentDate);
      const today = new Date();
      appt.setHours(0, 0, 0, 0);
      today.setHours(0, 0, 0, 0);
      return appt > today;
    })
    .sort((a, b) => new Date(a.appointmentDate) - new Date(b.appointmentDate));

  useEffect(() => {
    const fetchAll = async () => {
      try {
        const [apps, docs, pats] = await Promise.all([
          getAllAppointments(token),
          getAllDoctors(token),
          getAllPatientsApi(token),
        ]);

        setAppointments(apps || []);
        setDoctors(docs || []);
        setPatients(pats || []);
      } catch (e) {
        console.error("Error loading data:", e);
      }
    };
    fetchAll();
  }, [token]);

  useEffect(() => {
    const syncHeight = () => {
      if (appointmentsRef.current && upcomingRef.current) {
        upcomingRef.current.style.height =
          appointmentsRef.current.clientHeight + "px";
      }
    };
    setTimeout(syncHeight, 300);
    window.addEventListener("resize", syncHeight);
    return () => window.removeEventListener("resize", syncHeight);
  }, [appointments]);

  useEffect(() => {
    const admitEl = document.querySelector("#admitBar");
    const dischargeEl = document.querySelector("#dischargeBar");
    if (!admitEl || !dischargeEl) return;

    admitEl.innerHTML = "";
    dischargeEl.innerHTML = "";

    const admitBar = new ProgressBar.Line(admitEl, {
      strokeWidth: 5,
      easing: "easeInOut",
      duration: 1400,
      color: "#f3c062",
      trailColor: "transparent",
      trailWidth: 0,
    });

    const dischargeBar = new ProgressBar.Line(dischargeEl, {
      strokeWidth: 5,
      easing: "easeInOut",
      duration: 1400,
      color: "#ea74c2",
      trailColor: "transparent",
      trailWidth: 0,
    });

    admitBar.animate(0.75);
    dischargeBar.animate(0.55);
  }, []);

  const todays = todaysAppointments();
  const totalPages = Math.ceil(todays.length / rowsPerPage);
  const paginatedData = todays.slice(
    (page - 1) * rowsPerPage,
    page * rowsPerPage
  );

  // Compute live operational metrics from real appointments/patients
  const nowDate = new Date();
  const todayStr = nowDate.toISOString().slice(0, 10);
  const weekAgoDate = new Date(nowDate);
  weekAgoDate.setDate(nowDate.getDate() - 7);
  const monthAgoDate = new Date(nowDate);
  monthAgoDate.setDate(nowDate.getDate() - 30);

  const arrivedTodayCount = todays.filter(
    (a) => String(a.arrive) === "1"
  ).length;
  const totalArrivedCount = appointments.filter(
    (a) => String(a.arrive) === "1"
  ).length;
  const totalPendingCount = appointments.filter(
    (a) => String(a.arrive) !== "1" && String(a.arrive) !== "-1"
  ).length;
  const weekAppointmentsCount = appointments.filter((a) => {
    const d = new Date(a.appointmentDate);
    return d >= weekAgoDate && d <= nowDate;
  }).length;
  const monthAppointmentsCount = appointments.filter((a) => {
    const d = new Date(a.appointmentDate);
    return d >= monthAgoDate && d <= nowDate;
  }).length;
  const arrivedPercentage =
    appointments.length > 0
      ? Math.round((totalArrivedCount / appointments.length) * 100)
      : 0;
  const nextScheduled =
    upcomingAppointments[0] ||
    todays.find((a) => String(a.arrive) !== "1") ||
    todays[0] ||
    null;

  const cards = [
    {
      title: "Today's Appointments",
      value: countTodaysAppointments(),
      color: "#006194",
      icon: "calendar_month",
      badgeText: "Today's Intake",
      badgeClass: "bg-primary-subtle text-primary border border-primary-subtle",
    },
    {
      title: "Checked-In Today",
      value: arrivedTodayCount,
      color: "#16a34a",
      icon: "how_to_reg",
      badgeText: "Arrived",
      badgeClass: "bg-success-subtle text-success border border-success-subtle",
    },
    {
      title: "Attending Doctors",
      value: doctors.length,
      color: "#0284c7",
      icon: "stethoscope",
      badgeText: "Active Roster",
      badgeClass: "bg-info-subtle text-info border border-info-subtle",
    },
    {
      title: "Registered Patients",
      value: patients.length,
      color: "#f59e0b",
      icon: "groups",
      badgeText: "Patient Directory",
      badgeClass: "bg-warning-subtle text-warning border border-warning-subtle",
    },
  ];

  return (
    <div className="dashboard-container">
      <ToastContainer position="top-right" autoClose={2500} />
      {/* HEADER BANNER */}
      <div className="d-flex flex-column flex-md-row justify-content-between align-items-md-center gap-2 mb-4">
        <div>
          <div className="d-inline-flex align-items-center gap-1.5 text-primary fw-bold text-uppercase mb-1" style={{ fontSize: "11px", letterSpacing: "1px" }}>
            <span className="material-symbols-outlined" style={{ fontSize: "16px" }}>desk</span>
            AegisHealth Reception &amp; Admissions
          </div>
          <h2 className="fw-bold text-dark mb-0" style={{ fontSize: "24px", fontFamily: "'Plus Jakarta Sans', sans-serif" }}>
            Patient Intake &amp; Appointment Dispatch Hub
          </h2>
        </div>
        <div className="d-flex align-items-center gap-2">
          <button
            type="button"
            className="btn btn-sm btn-primary d-inline-flex align-items-center gap-1.5 fw-semibold px-3 py-2 rounded-3"
            style={{ backgroundColor: "#006194", borderColor: "#006194" }}
            onClick={() => setMenu("bookAppointment")}
          >
            <span className="material-symbols-outlined" style={{ fontSize: "18px" }}>add_circle</span>
            <span>Book Patient Appointment</span>
          </button>
        </div>
      </div>

      {/* ------------------------- Top Cards -------------------------- */}
      <div className="top-grid">
        {cards.map((card, i) => (
          <div key={i} className="flat-card">
            <div className="d-flex align-items-center justify-content-between w-100">
              <div
                className="flat-card-icon"
                style={{ backgroundColor: `${card.color}15`, color: card.color }}
              >
                <span className="material-symbols-outlined" style={{ fontSize: "28px" }}>
                  {card.icon}
                </span>
              </div>
              <span className={`badge rounded-pill px-2.5 py-1 ${card.badgeClass}`} style={{ fontSize: "11px" }}>
                {card.badgeText}
              </span>
            </div>
            <div className="flat-card-info">
              <h2>{card.value}</h2>
              <p>{card.title}</p>
            </div>
          </div>
        ))}
      </div>

      {/* ---------------------- Middle Section ------------------------- */}
      <div className="middle-grid">
        {/* ------------------- Today's Appointments (HTML TABLE) ------------------- */}
        <div ref={appointmentsRef} className="appointments-box">
          <div className="appointments-header">
            <h3>Today's Appointments</h3>
            <a href="#appointments" onClick={(e) => { e.preventDefault(); setMenu("showAppointments"); }}>
              Show all
            </a>
          </div>

          <div className="table-responsive">
            <table className="dashboard-table">
              <thead>
                <tr>
                  <th>ID</th>
                  <th>Doctor</th>
                  <th>Date & Time</th>
                  <th>Status</th>
                  <th>Action</th>
                </tr>
              </thead>
              <tbody>
                {paginatedData.length > 0 ? (
                  paginatedData.map((row) => (
                    <tr key={row.id}>
                      <td>{row.id}</td>
                      <td>{row.doctor?.name || "-"}</td>
                      <td>
                        {dateFormatter(row.appointmentDate)} |{" "}
                        {row.appointmentTime}
                      </td>
                      <td>
                        {(() => {
                          const statusLabel = getAppointmentStatusLabel(row);
                          return (
                            <span
                              className={`status ${
                                statusLabel === "Arrived"
                                  ? "arrived"
                                  : statusLabel === "Cancelled"
                                  ? "canceled"
                                  : "pending"
                              }`}
                            >
                              {statusLabel}
                            </span>
                          );
                        })()}
                      </td>
                      <td style={{ textAlign: "center" }}>
                        <RowActionsMenu
                          row={row}
                          onStatusChange={handleStatusChange}
                          onOpenVitals={openVitalsModal}
                        />
                      </td>
                    </tr>
                  ))
                ) : (
                  <tr>
                    <td colSpan="5" className="no-data">
                      No appointments for today
                    </td>
                  </tr>
                )}
              </tbody>
            </table>
          </div>

          {/* PAGINATION */}
          {totalPages > 1 && (
            <div className="pagination-footer">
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
          )}
        </div>

        {/* ------------------- Upcoming Appointments ------------------- */}
        <div ref={upcomingRef} className="upcoming-box">
          <div className="upcoming-header">
            <h3>Upcoming Appointments</h3>
            <a href="#upcoming" onClick={(e) => { e.preventDefault(); setMenu("showAppointments"); }}>
              Show all
            </a>
          </div>

          <div className="upcoming-list">
            {upcomingAppointments.length > 0 ? (
              upcomingAppointments.map((a) => (
                <div key={a.id} className="upcoming-item">
                  <img
                    src={
                      a.patient?.gender?.toLowerCase() === "female"
                        ? "img/female2.png"
                        : "img/maleRecep.png"
                    }
                    alt={a.patient?.name}
                  />
                  <div className="upcoming-info">
                    <h4>{a.patient?.name}</h4>
                    <p className="date">
                      {dateFormatter(a.appointmentDate)} | {a.appointmentTime}
                    </p>
                    <p className="doctor">Assigned Doctor: {a.doctor?.name}</p>
                  </div>
                </div>
              ))
            ) : (
              <p className="no-upcoming">No upcoming appointments</p>
            )}
          </div>
        </div>
      </div>

      {/* ------------------------ Bottom Section ------------------------ */}
      <div className="bottom-grid">
        {/* Intake & Check-In Summary */}
        <div className="admit-discharge-column">
          <div className="bottom-box">
            <div className="box-header">
              <h3>Appointment Intake</h3>
            </div>
            <div className="box-stats">
              <div>
                <span className="label">Today</span>
                <div className="value">{todays.length}</div>
              </div>
              <div>
                <span className="label">Last 7 Days</span>
                <div className="value">{weekAppointmentsCount}</div>
              </div>
              <div>
                <span className="label">Last 30 Days</span>
                <div className="value">{monthAppointmentsCount}</div>
              </div>
            </div>
            <div className="progress-wrapper">
              <div id="admitBar" className="progress-container" />
            </div>
          </div>

          <div className="bottom-box">
            <div className="box-header">
              <h3>Patient Check-Ins</h3>
            </div>
            <div className="box-stats">
              <div>
                <span className="label">Arrived Today</span>
                <div className="value">{arrivedTodayCount}</div>
              </div>
              <div>
                <span className="label">Total Arrived</span>
                <div className="value">{totalArrivedCount}</div>
              </div>
              <div>
                <span className="label">Upcoming</span>
                <div className="value">{upcomingAppointments.length}</div>
              </div>
            </div>
            <div className="progress-wrapper">
              <div id="dischargeBar" className="progress-container" />
            </div>
          </div>
        </div>

        {/* Appointment Completion Rate */}
        <div className="room-status bottom-box">
          <h3>Check-In Ratio</h3>
          <div className="donut-chart-container">
            <Doughnut
              data={{
                labels: ["Arrived", "Pending"],
                datasets: [
                  {
                    data:
                      appointments.length > 0
                        ? [totalArrivedCount, totalPendingCount]
                        : [0, 1],
                    backgroundColor: ["#ff8b7a", "#e0e0e0"],
                    borderWidth: 0,
                  },
                ],
              }}
              options={{
                cutout: "75%",
                plugins: { legend: { display: false } },
                maintainAspectRatio: false,
              }}
            />
            <div className="donut-center-text">{arrivedPercentage}%</div>
          </div>
          <div className="legend">
            <div className="legend-item">
              <span className="dot occupied" />
              Arrived ({totalArrivedCount})
            </div>
            <div className="legend-item">
              <span className="dot available" />
              Pending ({totalPendingCount})
            </div>
          </div>
        </div>

        {/* Next Scheduled Appointment */}
        <div className="operation-box bottom-box">
          <h3>Next Scheduled Visit</h3>
          <div className="op-card-content">
            <div className="op-icon-container">
              <FontAwesomeIcon icon={faHouseMedical} />
            </div>
            {nextScheduled ? (
              <div className="op-details">
                <div className="op-name">{nextScheduled.patient?.name || "Patient"}</div>
                <div className="op-row">
                  Department: <b>{nextScheduled.doctor?.department || "General"}</b>
                </div>
                <div className="op-row">Assigned Doctor: {nextScheduled.doctor?.name || "-"}</div>
                <div className="op-row">
                  Date: {nextScheduled.appointmentDate === todayStr ? "Today" : dateFormatter(nextScheduled.appointmentDate)}
                </div>
                <div className="op-row">Scheduled Time: {nextScheduled.appointmentTime}</div>
              </div>
            ) : (
              <div className="op-details">
                <div className="op-name">No Upcoming Visits</div>
                <div className="op-row">Schedule a new appointment to see it here.</div>
              </div>
            )}
          </div>
        </div>
      </div>

      {vitalsTarget && (
        <div className="modal show d-block" style={{ backgroundColor: "rgba(15, 23, 42, 0.55)", zIndex: 1055 }}>
          <div className="modal-dialog modal-dialog-centered">
            <div className="modal-content rounded-4 border-0 shadow">
              <div className="modal-header text-white" style={{ backgroundColor: "#006194" }}>
                <h5 className="modal-title fw-bold mb-0">
                  Check-In Triage Vitals (#APT-{vitalsTarget.id})
                </h5>
                <button type="button" className="btn-close btn-close-white" onClick={() => setVitalsTarget(null)} />
              </div>
              <div className="modal-body p-4">
                <div className="mb-3 small text-secondary">
                  Patient: <strong className="text-dark">{vitalsTarget.patient?.name}</strong> | Doctor:{" "}
                  <strong className="text-dark">{vitalsTarget.doctor?.name}</strong>
                </div>
                <div className="row g-3">
                  <div className="col-6">
                    <label className="form-label fw-semibold small">Blood Pressure</label>
                    <input
                      className="form-control"
                      placeholder="e.g. 120/80 mmHg"
                      value={vitalsForm.bloodPressure}
                      onChange={(e) => setVitalsForm({ ...vitalsForm, bloodPressure: e.target.value })}
                    />
                  </div>
                  <div className="col-6">
                    <label className="form-label fw-semibold small">Temperature</label>
                    <input
                      className="form-control"
                      placeholder="e.g. 98.6 F"
                      value={vitalsForm.temperature}
                      onChange={(e) => setVitalsForm({ ...vitalsForm, temperature: e.target.value })}
                    />
                  </div>
                  <div className="col-6">
                    <label className="form-label fw-semibold small">Pulse Rate</label>
                    <input
                      className="form-control"
                      placeholder="e.g. 76 bpm"
                      value={vitalsForm.pulseRate}
                      onChange={(e) => setVitalsForm({ ...vitalsForm, pulseRate: e.target.value })}
                    />
                  </div>
                  <div className="col-6">
                    <label className="form-label fw-semibold small">SpO2</label>
                    <input
                      className="form-control"
                      placeholder="e.g. 99%"
                      value={vitalsForm.spo2}
                      onChange={(e) => setVitalsForm({ ...vitalsForm, spo2: e.target.value })}
                    />
                  </div>
                  <div className="col-12">
                    <label className="form-label fw-semibold small">Chief Complaint</label>
                    <textarea
                      className="form-control"
                      rows="2"
                      placeholder="Primary symptoms reported at desk..."
                      value={vitalsForm.chiefComplaint}
                      onChange={(e) => setVitalsForm({ ...vitalsForm, chiefComplaint: e.target.value })}
                    />
                  </div>
                </div>
              </div>
              <div className="modal-footer">
                <button type="button" className="btn btn-outline-secondary" onClick={() => setVitalsTarget(null)}>Cancel</button>
                <button type="button" className="btn btn-primary" style={{ backgroundColor: "#006194" }} onClick={handleSaveVitals}>
                  Save Vitals
                </button>
              </div>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
