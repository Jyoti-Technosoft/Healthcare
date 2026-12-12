import React, { useEffect, useState } from "react";
import { getAllUsers, getAdminAnalyticsApi, getAuditLogsApi } from "../Api";
import Cookies from "js-cookie";
import "../../assets/css/Admin/adminDashboard.css";
import { useDispatch } from "react-redux";
import { setActiveTab } from "../../actions/submenuActions";
import { Bar } from "react-chartjs-2";
import {
  Chart as ChartJS,
  CategoryScale,
  LinearScale,
  BarElement,
  Title,
  Tooltip,
  Legend,
} from "chart.js";

ChartJS.register(CategoryScale, LinearScale, BarElement, Title, Tooltip, Legend);

export default function AdminDashboard() {
  const [users, setUsers] = useState([]);
  const [receptionist, setReceptionist] = useState([]);
  const [doctor, setDoctor] = useState([]);
  const [analytics, setAnalytics] = useState(null);
  const [auditLogs, setAuditLogs] = useState([]);
  const [auditSearch, setAuditSearch] = useState("");
  const [auditLimit, setAuditLimit] = useState(10);

  // --- PAGINATION STATE ---
  const [page, setPage] = useState(1);
  const [rowsPerPage, setRowsPerPage] = useState(5);

  const token = Cookies.get("authToken");
  const dispatch = useDispatch();

  const setMenu = (menu) => {
    dispatch(setActiveTab(menu));
  };

  useEffect(() => {
    const fetchData = async () => {
      try {
        const [usersRes, analyticsRes, logsRes] = await Promise.all([
          getAllUsers(token),
          getAdminAnalyticsApi(token).catch(() => null),
          getAuditLogsApi(token).catch(() => []),
        ]);
        const data = Array.isArray(usersRes) ? usersRes : [];
        setUsers(data);
        setReceptionist(data.filter((u) => u.role === "Receptionist"));
        setDoctor(data.filter((u) => u.role === "Doctor"));
        setAnalytics(analyticsRes);
        setAuditLogs(Array.isArray(logsRes) ? logsRes : []);
      } catch (error) {
        console.error("Error fetching users:", error);
      }
    };
    fetchData();
  }, [token]);

  // --- UPDATED LOGIC FOR TODAY'S USERS ---
  const todayUsersCount = () => {
    // Get today's date string (e.g., "Fri Nov 21 2025") based on local time
    const today = new Date().toDateString(); 

    return users.filter((user) => {
      // Ensure createdTime exists
      if (!user.createdTime) return false; 
      
      // Convert the DB timestamp to a date string
      const userDate = new Date(user.createdTime).toDateString();
      
      // Compare only the date part (ignoring time)
      return userDate === today;
    }).length;
  };

  // --- PAGINATION LOGIC ---
  const totalPages = Math.ceil(users.length / rowsPerPage);
  const startIndex = (page - 1) * rowsPerPage;
  const endIndex = startIndex + rowsPerPage;
  const paginatedData = users.slice(startIndex, endIndex);

  const cards = [
    {
      title: "Total Registered Users",
      value: users.length,
      badgeText: "All Roles",
      badgeClass: "text-primary bg-primary-subtle",
      icon: "groups",
      color: "#006194",
    },
    {
      title: "New Users Registered Today",
      value: todayUsersCount(),
      badgeText: "Active Today",
      badgeClass: "text-success bg-success-subtle",
      icon: "person_add",
      color: "#006947",
    },
    {
      title: "Active Front Desk Staff",
      value: receptionist.length,
      badgeText: "Clinical Front Desk",
      badgeClass: "text-warning bg-warning-subtle",
      icon: "support_agent",
      color: "#92400e",
    },
    {
      title: "Verified Clinical MDs",
      value: doctor.length,
      badgeText: "Board Certified",
      badgeClass: "text-info bg-info-subtle",
      icon: "stethoscope",
      color: "#0284c7",
    },
    {
      title: "Consultation Revenue",
      value: analytics ? `₹${analytics.totalRevenue}` : "₹0",
      badgeText: `${analytics?.totalAppointments ?? 0} Appointments`,
      badgeClass: "text-success bg-success-subtle",
      icon: "payments",
      color: "#16a34a",
    },
  ];

  const deptEntries = Object.entries(analytics?.appointmentsByDepartment || {});
  const revEntries = analytics?.revenueByDepartment || {};
  const deptChartData = {
    labels: deptEntries.map(([dept]) => dept),
    datasets: [
      {
        label: "Appointments",
        data: deptEntries.map(([, count]) => count),
        backgroundColor: "#006194",
        borderRadius: 6,
      },
      {
        label: "Revenue (₹ hundreds)",
        data: deptEntries.map(([dept]) => Math.round((revEntries[dept] || 0) / 100)),
        backgroundColor: "#16a34a",
        borderRadius: 6,
      },
    ],
  };

  return (
    <div className="admin-dashboard-container">
      {/* SECTION HEADER */}
      <div className="d-flex flex-column flex-md-row justify-content-between align-items-md-center gap-2 mb-4">
        <div>
          <div className="d-inline-flex align-items-center gap-1.5 text-primary fw-bold text-uppercase mb-1" style={{ fontSize: "11px", letterSpacing: "1px" }}>
            <span className="material-symbols-outlined" style={{ fontSize: "16px" }}>admin_panel_settings</span>
            AegisHealth Enterprise Administration
          </div>
          <h2 className="fw-bold text-dark mb-0" style={{ fontSize: "24px", fontFamily: "'Plus Jakarta Sans', sans-serif" }}>
            Clinical User &amp; Access Governance
          </h2>
        </div>
        <div className="d-flex align-items-center gap-2">
          <button
            type="button"
            className="btn btn-sm btn-primary d-inline-flex align-items-center gap-1.5 fw-semibold px-3 py-2 rounded-3"
            style={{ backgroundColor: "#006194", borderColor: "#006194" }}
            onClick={() => setMenu("registerUsers")}
          >
            <span className="material-symbols-outlined" style={{ fontSize: "18px" }}>person_add</span>
            <span>Register New User</span>
          </button>
        </div>
      </div>

      {/* TOP BENTO STAT GRID */}
      <div className="admin-top-grid">
        {cards.map((card, index) => (
          <div key={index} className="flat-card">
            <div className="d-flex align-items-center justify-content-between w-100">
              <div className="flat-card-icon" style={{ backgroundColor: `${card.color}15`, color: card.color }}>
                <span className="material-symbols-outlined" style={{ fontSize: "28px" }}>{card.icon}</span>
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

      {/* MIDDLE GRID: AUDIT TABLE */}
      {deptEntries.length > 0 && (
        <div className="appointments-box mb-4 p-4">
          <div className="d-flex flex-wrap align-items-center justify-content-between gap-2 mb-3">
            <div>
              <h3 className="mb-0 fw-bold" style={{ fontSize: "17px" }}>Department Volume &amp; Revenue Overview</h3>
              <small className="text-muted">
                Arrived: {analytics?.appointmentsByStatus?.Arrived || 0} &bull; Pending:{" "}
                {analytics?.appointmentsByStatus?.Pending || 0} &bull; Cancelled:{" "}
                {analytics?.appointmentsByStatus?.Cancelled || 0} &bull; Completed Reports:{" "}
                {analytics?.totalHealthReports || 0}
              </small>
            </div>
          </div>
          <div style={{ height: "230px" }}>
            <Bar
              data={deptChartData}
              options={{
                responsive: true,
                maintainAspectRatio: false,
                plugins: { legend: { position: "top" } },
                scales: { y: { beginAtZero: true } },
              }}
            />
          </div>
        </div>
      )}

      <div className="admin-middle-grid">
        <div className="appointments-box">
          <div className="appointments-header">
            <div className="d-flex align-items-center gap-2">
              <span className="material-symbols-outlined text-primary" style={{ fontSize: "22px" }}>manage_accounts</span>
              <h3 className="mb-0">Directory Audit &amp; System Accounts</h3>
            </div>
            <button
              type="button"
              className="btn btn-link p-0 text-decoration-none fw-semibold"
              style={{ color: "#006194", fontSize: "13px" }}
              onClick={() => setMenu("usersList")}
            >
              View Full User Roster &rarr;
            </button>
          </div>

          {/* TABLE CONTENT */}
          <div className="box-content">
            <div className="table-wrapper">
              <table className="admin-table">
                <thead>
                  <tr>
                    <th>User ID</th>
                    <th>Clinical Email / Identity</th>
                    <th>System Scope / Role</th>
                  </tr>
                </thead>
                <tbody>
                  {paginatedData.length > 0 ? (
                    paginatedData.map((user) => (
                      <tr key={user.id}>
                        <td className="fw-semibold text-secondary">#{user.id}</td>
                        <td className="fw-medium text-dark">{user.email || "-"}</td>
                        <td>
                          <span
                            className="badge px-2.5 py-1 rounded-pill"
                            style={{
                              backgroundColor:
                                user.role === "Doctor"
                                  ? "#e0f2fe"
                                  : user.role === "Receptionist"
                                  ? "#fef3c7"
                                  : user.role === "SuperAdmin"
                                  ? "#fee2e2"
                                  : "#f1f5f9",
                              color:
                                user.role === "Doctor"
                                  ? "#0284c7"
                                  : user.role === "Receptionist"
                                  ? "#b45309"
                                  : user.role === "SuperAdmin"
                                  ? "#b91c1c"
                                  : "#475569",
                              fontSize: "12px",
                              fontWeight: "600",
                            }}
                          >
                            {user.role || "User"}
                          </span>
                        </td>
                      </tr>
                    ))
                  ) : (
                    <tr>
                      <td colSpan="3" className="no-data">
                        No users found
                      </td>
                    </tr>
                  )}
                </tbody>
              </table>
            </div>
          </div>

          {/* --- PAGINATION FOOTER --- */}
          {users.length > 0 && (
            <div className="pagination-footer">
              <label>Rows per page:</label>
              <select
                value={rowsPerPage}
                onChange={(e) => {
                  setRowsPerPage(Number(e.target.value));
                  setPage(1);
                }}
              >
                <option value={5}>5</option>
                <option value={10}>10</option>
                <option value={20}>20</option>
              </select>

              <span>
                {startIndex + 1}–{Math.min(endIndex, users.length)} of{" "}
                {users.length}
              </span>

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
      </div>

      {/* SECURITY & CLINICAL AUDIT TRAIL */}
      {(() => {
        const q = auditSearch.trim().toLowerCase();
        const filteredLogs = q
          ? auditLogs.filter(
              (log) =>
                (log.action || "").toLowerCase().includes(q) ||
                (log.actorEmail || "").toLowerCase().includes(q) ||
                (log.details || "").toLowerCase().includes(q) ||
                (log.targetType || "").toLowerCase().includes(q)
            )
          : auditLogs;
        const displayedLogs = auditLimit === "all" ? filteredLogs : filteredLogs.slice(0, Number(auditLimit));
        return (
          <div className="appointments-box mt-4">
            <div className="appointments-header flex-wrap gap-2">
              <div className="d-flex align-items-center gap-2">
                <span className="material-symbols-outlined text-primary" style={{ fontSize: "22px" }}>verified_user</span>
                <h3 className="mb-0">Recent Security &amp; Clinical Audit Trail</h3>
              </div>
              <div className="d-flex flex-wrap align-items-center gap-2">
                <input
                  type="text"
                  className="form-control form-control-sm"
                  style={{ width: "210px" }}
                  placeholder="Filter action, actor, or target..."
                  value={auditSearch}
                  onChange={(e) => setAuditSearch(e.target.value)}
                />
                <select
                  className="form-select form-select-sm"
                  style={{ width: "auto" }}
                  value={auditLimit}
                  onChange={(e) => setAuditLimit(e.target.value)}
                >
                  <option value={10}>Show 10</option>
                  <option value={25}>Show 25</option>
                  <option value="all">Show all ({filteredLogs.length})</option>
                </select>
                <span className="badge bg-light text-secondary border">
                  {displayedLogs.length} of {filteredLogs.length} events
                </span>
              </div>
            </div>
            <div className="box-content">
              <div className="table-wrapper">
                <table className="admin-table">
                  <thead>
                    <tr>
                      <th>Action</th>
                      <th>Actor</th>
                      <th>Target</th>
                      <th>Details</th>
                      <th>Timestamp</th>
                    </tr>
                  </thead>
                  <tbody>
                    {displayedLogs.length > 0 ? (
                      displayedLogs.map((log) => (
                        <tr key={log.id}>
                          <td>
                            <span className="badge bg-primary-subtle text-primary rounded-pill px-2.5 py-1" style={{ fontSize: "11px" }}>
                              {log.action}
                            </span>
                          </td>
                          <td className="fw-medium text-dark">
                            {log.actorEmail || "System"}{" "}
                            <small className="text-muted">({log.actorRole || "-"})</small>
                          </td>
                          <td className="text-secondary">
                            {log.targetType || "-"} {log.targetId ? `#${log.targetId}` : ""}
                          </td>
                          <td className="text-muted" style={{ maxWidth: "300px" }}>
                            {log.details || "-"}
                          </td>
                          <td className="text-secondary" style={{ fontSize: "12px", whiteSpace: "nowrap" }}>
                            {log.createdTime ? new Date(log.createdTime).toLocaleString() : "-"}
                          </td>
                        </tr>
                      ))
                    ) : (
                      <tr>
                        <td colSpan="5" className="no-data">
                          {auditLogs.length > 0
                            ? "No audit events match your filter."
                            : "Audit events will appear automatically as users sign in and update clinical records."}
                        </td>
                      </tr>
                    )}
                  </tbody>
                </table>
              </div>
            </div>
          </div>
        );
      })()}
    </div>
  );
}