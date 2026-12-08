(function () {
    const { apiFetch, escapeHtml } = window.EVMap;

    async function loadAll() {
        await Promise.all([
            loadDashboardStats(),
            loadPendingStations(),
            loadAllStations(),
            loadUsers(),
            loadBookings(),
            loadComplaints(),
            loadSyncLogs()
        ]);
    }

    async function loadDashboardStats() {
        const res = await apiFetch("/api/admin/dashboard");
        const d = res.data;
        document.getElementById("kpiUsers").textContent = d.totalUsers;
        document.getElementById("kpiVerified").textContent = d.totalVerifiedStations;
        document.getElementById("kpiPending").textContent = d.pendingStations;
        document.getElementById("kpiConnectors").textContent = d.totalConnectors;
        document.getElementById("kpiBookings").textContent = d.totalBookings;
        document.getElementById("kpiComplaints").textContent = d.openComplaints;

        const breakdown = d.availabilityBreakdown || {};
        document.getElementById("breakdownBadges").innerHTML = Object.entries(breakdown)
            .map(([k, v]) => `<span class="badge badge-status-${escapeHtml(k)}">${escapeHtml(k)}: ${v}</span>`)
            .join("");

        const syncChip = document.getElementById("lastSyncChip");
        if (d.latestSyncLog) {
            syncChip.textContent = `Last Sync: ${d.latestSyncLog.status} (${(d.latestSyncLog.startedAt || "").replace("T", " ").slice(0, 16)})`;
        } else {
            syncChip.textContent = "Last Sync: Not run yet";
        }
    }

    async function loadPendingStations() {
        const res = await apiFetch("/api/admin/stations/pending?size=50");
        const list = res.data.content || [];
        document.getElementById("pendingCountBadge").textContent = `${list.length} pending`;
        const body = document.getElementById("adminPendingBody");
        if (list.length === 0) {
            body.innerHTML = '<tr><td colspan="5" class="text-center text-muted py-4">No pending submissions.</td></tr>';
            return;
        }
        body.innerHTML = list.map(s => `
            <tr>
                <td>
                    <div class="fw-semibold">${escapeHtml(s.stationName)}</div>
                    <div class="small text-muted">${escapeHtml(s.address)}</div>
                </td>
                <td class="text-nowrap">${escapeHtml(s.operatorName)}</td>
                <td class="text-nowrap">${escapeHtml(s.city)}, ${escapeHtml(s.state)}</td>
                <td class="text-nowrap font-monospace small">${s.latitude}, ${s.longitude}</td>
                <td class="text-end text-nowrap">
                    <button class="btn btn-sm btn-success me-1" onclick="window.AdminDash.approveStation(${s.id})">Approve</button>
                    <button class="btn btn-sm btn-outline-danger" onclick="window.AdminDash.rejectStation(${s.id})">Reject</button>
                </td>
            </tr>
        `).join("");
    }

    async function loadAllStations() {
        const res = await apiFetch("/api/admin/stations?size=50");
        const list = res.data.content || [];
        document.getElementById("allStationsCountBadge").textContent = `${list.length} stations`;
        document.getElementById("adminAllStationsBody").innerHTML = list.map(s => `
            <tr>
                <td>
                    <a href="/stations/${s.id}" class="fw-semibold text-decoration-none">${escapeHtml(s.stationName)}</a>
                    <div class="small text-muted">${escapeHtml(s.operatorName || "")}</div>
                </td>
                <td class="text-nowrap">${escapeHtml(s.city)}</td>
                <td class="text-nowrap">${escapeHtml(s.sourceType)} ${s.demo ? '<span class="demo-pill ms-1">DEMO</span>' : ''}</td>
                <td class="text-nowrap"><span class="badge ${s.verificationStatus === "APPROVED" ? "bg-success-subtle text-success border border-success-subtle" : "bg-warning-subtle text-dark border"}">${escapeHtml(s.verificationStatus)}</span></td>
                <td class="text-nowrap"><span class="badge ${s.operationalStatus === "ACTIVE" ? "bg-success" : "bg-warning text-dark"}">${escapeHtml(s.operationalStatus)}</span></td>
                <td class="text-center text-nowrap fw-semibold">${s.availableChargers} / ${s.totalChargers}</td>
                <td class="text-end text-nowrap">
                    <button class="btn btn-sm btn-outline-secondary" onclick="window.AdminDash.toggleStationOp(${s.id}, '${s.operationalStatus === "ACTIVE" ? "INACTIVE" : "ACTIVE"}')">
                        ${s.operationalStatus === "ACTIVE" ? "Deactivate" : "Activate"}
                    </button>
                </td>
            </tr>
        `).join("");
    }

    async function loadUsers() {
        const res = await apiFetch("/api/admin/users?size=50");
        const list = res.data.content || [];
        document.getElementById("usersCountBadge").textContent = `${list.length} users`;
        document.getElementById("adminUsersBody").innerHTML = list.map(u => `
            <tr>
                <td class="fw-semibold text-nowrap">${escapeHtml(u.fullName)}</td>
                <td>${escapeHtml(u.email)}</td>
                <td class="text-nowrap"><span class="badge bg-dark">${escapeHtml(u.role)}</span></td>
                <td class="text-nowrap"><span class="badge ${u.status === "ACTIVE" ? "bg-success" : "bg-danger"}">${escapeHtml(u.status)}</span></td>
                <td class="text-end text-nowrap">
                    ${u.role !== "ADMIN"
                        ? `<button class="btn btn-sm btn-outline-warning" onclick="window.AdminDash.toggleUserStatus(${u.id}, '${u.status === "ACTIVE" ? "SUSPENDED" : "ACTIVE"}')">
                             ${u.status === "ACTIVE" ? "Suspend" : "Activate"}
                           </button>`
                        : '<span class="text-muted small">Protected</span>'}
                </td>
            </tr>
        `).join("");
    }

    async function loadBookings() {
        const res = await apiFetch("/api/admin/bookings?size=50");
        const list = res.data.content || [];
        document.getElementById("bookingsCountBadge").textContent = `${list.length} bookings`;
        const body = document.getElementById("adminBookingsBody");
        if (list.length === 0) {
            body.innerHTML = '<tr><td colspan="7" class="text-center text-muted py-4">No bookings recorded yet.</td></tr>';
            return;
        }
        body.innerHTML = list.map(b => `
            <tr>
                <td class="fw-semibold text-nowrap font-monospace">${escapeHtml(b.bookingReference)}</td>
                <td class="text-nowrap">${escapeHtml(b.userName)}</td>
                <td>${escapeHtml(b.stationName)}</td>
                <td class="text-nowrap">${escapeHtml(b.connectorType)}</td>
                <td class="text-nowrap">${escapeHtml((b.startTime || "").replace("T", " ").slice(0, 16))}</td>
                <td class="text-end text-nowrap fw-semibold">&#8377;${b.estimatedAmount}</td>
                <td class="text-nowrap"><span class="badge ${b.bookingStatus === "CONFIRMED" ? "bg-success" : (b.bookingStatus === "CANCELLED" ? "bg-danger" : "bg-secondary")}">${escapeHtml(b.bookingStatus)}</span></td>
            </tr>
        `).join("");
    }

    async function loadComplaints() {
        const res = await apiFetch("/api/admin/complaints?size=50");
        const list = res.data.content || [];
        document.getElementById("complaintsCountBadge").textContent = `${list.length} reports`;
        const body = document.getElementById("adminComplaintsBody");
        if (list.length === 0) {
            body.innerHTML = '<tr><td colspan="6" class="text-center text-muted py-4">No complaints submitted.</td></tr>';
            return;
        }
        body.innerHTML = list.map(c => `
            <tr>
                <td class="fw-semibold">${escapeHtml(c.stationName)}</td>
                <td class="text-nowrap">${escapeHtml(c.userName)}</td>
                <td class="text-nowrap">${escapeHtml(c.complaintType)}</td>
                <td>${escapeHtml(c.description)}</td>
                <td class="text-nowrap"><span class="badge bg-warning text-dark">${escapeHtml(c.status)}</span></td>
                <td class="text-end text-nowrap">
                    <button class="btn btn-sm btn-outline-success me-1" onclick="window.AdminDash.resolveComplaint(${c.id}, 'RESOLVED')">Resolve</button>
                    <button class="btn btn-sm btn-outline-secondary" onclick="window.AdminDash.resolveComplaint(${c.id}, 'DISMISSED')">Dismiss</button>
                </td>
            </tr>
        `).join("");
    }

    async function loadSyncLogs() {
        const res = await apiFetch("/api/admin/sync-logs?size=15");
        const list = res.data.content || [];
        const body = document.getElementById("syncLogsBody");
        if (list.length === 0) {
            body.innerHTML = '<tr><td colspan="8" class="text-center text-muted py-4">No synchronization runs yet.</td></tr>';
            return;
        }
        body.innerHTML = list.map(l => `
            <tr>
                <td class="text-nowrap">${escapeHtml((l.startedAt || "").replace("T", " ").slice(0, 16))}</td>
                <td class="text-nowrap">${escapeHtml(l.targetCity || l.targetState || "India")}</td>
                <td class="text-nowrap"><span class="badge ${l.status === "SUCCESS" ? "bg-success" : "bg-warning text-dark"}">${escapeHtml(l.status)}</span></td>
                <td class="text-end">${l.fetchedCount}</td>
                <td class="text-end">${l.importedCount}</td>
                <td class="text-end">${l.updatedCount}</td>
                <td class="text-end">${l.skippedCount}</td>
                <td class="text-end">${l.failedCount}</td>
            </tr>
        `).join("");
    }

    document.getElementById("ocmImportForm").addEventListener("submit", async (e) => {
        e.preventDefault();
        const btn = document.getElementById("btnStartImport");
        const box = document.getElementById("importResultBox");
        btn.disabled = true;
        btn.innerHTML = '<span class="spinner-border spinner-border-sm me-1"></span>Importing...';
        box.classList.add("d-none");

        try {
            const res = await apiFetch("/api/admin/sync-stations", {
                method: "POST",
                body: JSON.stringify({
                    state: document.getElementById("importState").value,
                    city: document.getElementById("importCity").value,
                    radiusKm: 50,
                    maxResults: 100
                })
            });
            const d = res.data;
            box.className = `alert ${d.status === "SUCCESS" ? "alert-success" : "alert-warning"} mt-3 small mb-0`;
            box.innerHTML = `
                <strong>Status:</strong> ${escapeHtml(d.status)}<br>
                Imported: <strong>${d.importedCount}</strong> | Updated: <strong>${d.updatedCount}</strong> |
                Duplicates/Skipped: <strong>${d.skippedCount}</strong> | Failed: <strong>${d.failedCount}</strong>
                ${d.errorMessage ? `<div class="mt-1">${escapeHtml(d.errorMessage)}</div>` : ""}
            `;
            box.classList.remove("d-none");
            await Promise.all([loadSyncLogs(), loadDashboardStats(), loadAllStations()]);
        } catch (err) {
            box.className = "alert alert-danger mt-3 small mb-0";
            box.textContent = err.message;
            box.classList.remove("d-none");
        } finally {
            btn.disabled = false;
            btn.innerHTML = '<i class="bi bi-arrow-repeat me-1"></i>Start Synchronization';
        }
    });

    window.AdminDash = {
        approveStation: async (id) => {
            await apiFetch(`/api/admin/stations/${id}/approve`, { method: "PUT" });
            loadAll();
        },
        rejectStation: async (id) => {
            const reason = prompt("Reason for rejecting this submission:") || "Rejected by admin";
            await apiFetch(`/api/admin/stations/${id}/reject`, {
                method: "PUT",
                body: JSON.stringify({ reason })
            });
            loadAll();
        },
        toggleStationOp: async (id, operationalStatus) => {
            await apiFetch(`/api/admin/stations/${id}/operational-status`, {
                method: "PUT",
                body: JSON.stringify({ operationalStatus })
            });
            loadAllStations();
        },
        toggleUserStatus: async (id, status) => {
            await apiFetch(`/api/admin/users/${id}/status`, {
                method: "PUT",
                body: JSON.stringify({ status })
            });
            loadUsers();
        },
        resolveComplaint: async (id, status) => {
            const adminNotes = prompt("Resolution note (optional):") || "";
            await apiFetch(`/api/admin/complaints/${id}`, {
                method: "PUT",
                body: JSON.stringify({ status, adminNotes })
            });
            loadComplaints();
            loadDashboardStats();
        }
    };

    document.addEventListener("DOMContentLoaded", loadAll);
})();
