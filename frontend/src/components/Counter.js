import React, { useEffect, useState } from "react";
import Header from "./Header";
import { getPublicOpdQueueApi } from "./Api";

export default function Counter() {
  const [queue, setQueue] = useState([]);
  const [loading, setLoading] = useState(true);
  const [lastUpdated, setLastUpdated] = useState("");

  const fetchQueue = async () => {
    try {
      const data = await getPublicOpdQueueApi();
      setQueue(Array.isArray(data) ? data : []);
      setLastUpdated(new Date().toLocaleTimeString());
    } catch (err) {
      console.error("Failed to load OPD queue:", err);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchQueue();
    const timer = setInterval(fetchQueue, 15000);
    return () => clearInterval(timer);
  }, []);

  const badgeStyle = (status) => {
    if (status === "Arrived") return "bg-success-subtle text-success border-success-subtle";
    if (status === "Completed") return "bg-primary-subtle text-primary border-primary-subtle";
    return "bg-warning-subtle text-dark border-warning-subtle";
  };

  return (
    <div style={{ minHeight: "100vh", backgroundColor: "#f8fafc" }}>
      <Header />
      <div className="container py-5">
        <div className="d-flex flex-column flex-md-row justify-content-between align-items-md-center gap-2 mb-4 pb-3 border-bottom">
          <div>
            <div className="d-inline-flex align-items-center gap-1.5 text-primary fw-bold text-uppercase mb-1" style={{ fontSize: "11px", letterSpacing: "1px" }}>
              <span className="material-symbols-outlined" style={{ fontSize: "16px" }}>monitor</span>
              Live OPD Waiting Room Display
            </div>
            <h2 className="fw-bold text-dark mb-0" style={{ fontFamily: "'Plus Jakarta Sans', sans-serif" }}>
              Today&apos;s Consultation Queue
            </h2>
          </div>
          <div className="d-flex align-items-center gap-2">
            <span className="badge bg-white text-secondary border px-3 py-2 rounded-pill">
              Auto-refreshes every 15s {lastUpdated ? `• Updated ${lastUpdated}` : ""}
            </span>
          </div>
        </div>

        <div className="card border-0 shadow-sm rounded-4 overflow-hidden">
          <div className="table-responsive">
            <table className="table table-hover align-middle mb-0">
              <thead className="table-light">
                <tr>
                  <th className="py-3 px-4">Token</th>
                  <th className="py-3">Patient</th>
                  <th className="py-3">Consulting Doctor</th>
                  <th className="py-3">Department</th>
                  <th className="py-3">Time Slot</th>
                  <th className="py-3 px-4">Status</th>
                </tr>
              </thead>
              <tbody>
                {loading ? (
                  <tr>
                    <td colSpan="6" className="text-center py-5 text-muted">
                      Loading live queue...
                    </td>
                  </tr>
                ) : queue.length === 0 ? (
                  <tr>
                    <td colSpan="6" className="text-center py-5 text-muted">
                      No active appointments scheduled for today yet.
                    </td>
                  </tr>
                ) : (
                  queue.map((item) => (
                    <tr key={item.token}>
                      <td className="py-3 px-4 fw-bold font-monospace text-primary">#{item.token}</td>
                      <td className="py-3 fw-semibold">{item.initials}</td>
                      <td className="py-3">{item.doctorName}</td>
                      <td className="py-3 text-secondary">{item.department}</td>
                      <td className="py-3">{item.appointmentTime}</td>
                      <td className="py-3 px-4">
                        <span className={`badge border rounded-pill px-3 py-1.5 ${badgeStyle(item.status)}`}>
                          {item.status}
                        </span>
                      </td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
        </div>
      </div>
    </div>
  );
}
