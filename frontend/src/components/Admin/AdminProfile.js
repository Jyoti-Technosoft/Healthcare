import React, { useEffect, useState } from "react";
import Cookies from "js-cookie";
import { getAdminApi } from "../Api";

export default function AdminProfile() {
  const userId = Cookies.get("userId");
  const token = Cookies.get("authToken");
  const role = Cookies.get("role");
  const emailCookie = Cookies.get("email");
  const [profile, setProfile] = useState(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const fetchProfile = async () => {
      try {
        const data = await getAdminApi(userId, token);
        setProfile(data);
      } catch (err) {
        console.error("Failed to fetch admin profile:", err);
      } finally {
        setLoading(false);
      }
    };
    if (userId) fetchProfile();
    else setLoading(false);
  }, [userId, token]);

  return (
    <div className="admin-dashboard-container">
      <div className="appointments-box p-4">
        <div className="d-flex align-items-center justify-content-between pb-3 mb-4 border-bottom">
          <div>
            <div className="d-inline-flex align-items-center gap-1.5 text-primary fw-bold text-uppercase mb-1" style={{ fontSize: "11px", letterSpacing: "1px" }}>
              <span className="material-symbols-outlined" style={{ fontSize: "16px" }}>admin_panel_settings</span>
              Administration Profile
            </div>
            <h2 className="fw-bold text-dark mb-0" style={{ fontSize: "22px", fontFamily: "'Plus Jakarta Sans', sans-serif" }}>
              {profile?.name || (role === "SuperAdmin" ? "Super Admin" : "Administrator")}
            </h2>
          </div>
          <span className="badge bg-primary-subtle text-primary border border-primary-subtle px-3 py-2 rounded-pill fw-semibold">
            {role || profile?.role || "Admin"}
          </span>
        </div>

        {loading ? (
          <p className="text-muted py-3 mb-0">Loading profile details...</p>
        ) : (
          <div className="row g-3">
            <div className="col-md-6">
              <div className="p-3 rounded-3 bg-light border">
                <small className="text-secondary d-block">Email Address</small>
                <strong className="text-dark">{profile?.user?.email || profile?.email || emailCookie || "-"}</strong>
              </div>
            </div>
            <div className="col-md-6">
              <div className="p-3 rounded-3 bg-light border">
                <small className="text-secondary d-block">Account ID</small>
                <strong className="text-dark">#{userId || "-"}</strong>
              </div>
            </div>
            {profile?.contact && (
              <div className="col-md-4">
                <div className="p-3 rounded-3 bg-light border">
                  <small className="text-secondary d-block">Contact Number</small>
                  <strong className="text-dark">{profile.contact}</strong>
                </div>
              </div>
            )}
            {profile?.gender && (
              <div className="col-md-4">
                <div className="p-3 rounded-3 bg-light border">
                  <small className="text-secondary d-block">Gender</small>
                  <strong className="text-dark">{profile.gender}</strong>
                </div>
              </div>
            )}
            {profile?.address && (
              <div className="col-md-4">
                <div className="p-3 rounded-3 bg-light border">
                  <small className="text-secondary d-block">Address</small>
                  <strong className="text-dark">{profile.address}</strong>
                </div>
              </div>
            )}
          </div>
        )}
      </div>
    </div>
  );
}
