(function () {
    const { apiFetch, escapeHtml } = window.EVMap;
    const DEFAULT_COORDS = [18.5204, 73.8567];

    let activeStationId = null;
    let editingStationId = null;
    let pickerMap = null;
    let pickerMarker = null;

    const stationModalEl = document.getElementById("stationFormModal");
    const stationModal = new bootstrap.Modal(stationModalEl);

    function initPickerMap() {
        if (pickerMap) return;
        pickerMap = L.map("ownerMapPicker").setView(DEFAULT_COORDS, 11);
        L.tileLayer("https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png", {
            maxZoom: 19,
            attribution: '&copy; OpenStreetMap'
        }).addTo(pickerMap);

        pickerMarker = L.marker(DEFAULT_COORDS, { draggable: true }).addTo(pickerMap);

        pickerMarker.on("dragend", () => {
            const pos = pickerMarker.getLatLng();
            setCoordinateInputs(pos.lat, pos.lng);
        });

        pickerMap.on("click", (e) => {
            setPickerPosition(e.latlng.lat, e.latlng.lng, false);
        });
    }

    function setCoordinateInputs(lat, lng) {
        document.getElementById("stLat").value = Number(lat).toFixed(6);
        document.getElementById("stLng").value = Number(lng).toFixed(6);
    }

    function setPickerPosition(lat, lng, centerMap) {
        setCoordinateInputs(lat, lng);
        if (pickerMarker) {
            pickerMarker.setLatLng([lat, lng]);
        }
        if (pickerMap && centerMap) {
            pickerMap.setView([lat, lng], 14);
        }
    }

    stationModalEl.addEventListener("shown.bs.modal", () => {
        initPickerMap();
        setTimeout(() => {
            pickerMap.invalidateSize();
            const lat = parseFloat(document.getElementById("stLat").value) || DEFAULT_COORDS[0];
            const lng = parseFloat(document.getElementById("stLng").value) || DEFAULT_COORDS[1];
            setPickerPosition(lat, lng, true);
        }, 120);
    });

    ["stLat", "stLng"].forEach((id) => {
        document.getElementById(id).addEventListener("change", () => {
            const lat = parseFloat(document.getElementById("stLat").value);
            const lng = parseFloat(document.getElementById("stLng").value);
            if (!Number.isNaN(lat) && !Number.isNaN(lng) && lat >= -90 && lat <= 90 && lng >= -180 && lng <= 180) {
                if (pickerMarker && pickerMap) {
                    pickerMarker.setLatLng([lat, lng]);
                    pickerMap.panTo([lat, lng]);
                }
            }
        });
    });

    document.getElementById("btnPickerUseGps").addEventListener("click", () => {
        if (!navigator.geolocation) {
            showStationFeedback("Geolocation is not supported by your browser.", "warning");
            return;
        }
        navigator.geolocation.getCurrentPosition(
            (pos) => setPickerPosition(pos.coords.latitude, pos.coords.longitude, true),
            () => showStationFeedback("Could not read GPS location. Click directly on the map to drop a pin.", "warning"),
            { enableHighAccuracy: true, timeout: 10000 }
        );
    });

    function showStationFeedback(msg, type) {
        const fb = document.getElementById("stationFormFeedback");
        fb.className = `alert alert-${type} mt-3 py-2 mb-0`;
        fb.textContent = msg;
        fb.classList.remove("d-none");
    }

    function openCreateStation() {
        editingStationId = null;
        document.getElementById("stationForm").reset();
        document.getElementById("stState").value = "Maharashtra";
        document.getElementById("stOpen").value = "06:00";
        document.getElementById("stClose").value = "23:00";
        document.getElementById("stReservable").checked = true;
        document.getElementById("stLat").value = DEFAULT_COORDS[0].toFixed(6);
        document.getElementById("stLng").value = DEFAULT_COORDS[1].toFixed(6);
        document.getElementById("stationModalTitle").textContent = "Submit Charging Station Listing";
        document.getElementById("btnSubmitStationForm").textContent = "Submit Station";
        document.getElementById("stationPendingNotice").classList.remove("d-none");
        document.getElementById("initialConnectorSection").classList.remove("d-none");
        document.getElementById("stationFormFeedback").classList.add("d-none");
        stationModal.show();
    }

    async function openEditStation(stationId) {
        editingStationId = stationId;
        document.getElementById("stationModalTitle").textContent = "Edit Charging Station";
        document.getElementById("btnSubmitStationForm").textContent = "Save Changes";
        document.getElementById("stationPendingNotice").classList.add("d-none");
        document.getElementById("initialConnectorSection").classList.add("d-none");
        document.getElementById("stationFormFeedback").classList.add("d-none");

        try {
            const res = await apiFetch(`/api/stations/${stationId}`);
            const st = res.data;
            document.getElementById("stName").value = st.stationName || "";
            document.getElementById("stOperator").value = st.operatorName || "";
            document.getElementById("stAddress").value = st.address || "";
            document.getElementById("stArea").value = st.area || "";
            document.getElementById("stCity").value = st.city || "";
            document.getElementById("stState").value = st.state || "";
            document.getElementById("stPin").value = st.postalCode || "";
            document.getElementById("stLat").value = Number(st.latitude).toFixed(6);
            document.getElementById("stLng").value = Number(st.longitude).toFixed(6);
            document.getElementById("stPhone").value = st.contactPhone || "";
            document.getElementById("stEmail").value = st.contactEmail || "";
            document.getElementById("stDesc").value = st.description || "";
            document.getElementById("st24x7").checked = Boolean(st.open24x7);
            document.getElementById("stOpen").value = st.openingTime ? st.openingTime.slice(0, 5) : "06:00";
            document.getElementById("stClose").value = st.closingTime ? st.closingTime.slice(0, 5) : "23:00";
            document.getElementById("stReservable").checked = Boolean(st.reservationSupported);
            stationModal.show();
        } catch (err) {
            alert(err.message);
        }
    }

    async function loadOwnerDashboard() {
        await Promise.all([loadOwnerStations(), loadOwnerBookings()]);
    }

    async function loadOwnerStations() {
        const tbody = document.getElementById("ownerStationsBody");
        try {
            const res = await apiFetch("/api/owner/stations");
            const stations = res.data || [];

            document.getElementById("statOwnerTotal").textContent = stations.length;
            document.getElementById("statOwnerApproved").textContent = stations.filter(s => s.verificationStatus === "APPROVED").length;
            document.getElementById("statOwnerPending").textContent = stations.filter(s => s.verificationStatus === "PENDING").length;

            if (stations.length === 0) {
                tbody.innerHTML = '<tr><td colspan="6" class="text-center text-muted py-4">You have not registered any stations yet.</td></tr>';
                return;
            }

            tbody.innerHTML = stations.map(st => {
                const verBadge = st.verificationStatus === "APPROVED" ? "bg-success"
                    : (st.verificationStatus === "PENDING" ? "bg-warning text-dark" : "bg-danger");
                return `
                    <tr>
                        <td>
                            <div class="fw-semibold">${escapeHtml(st.stationName)}</div>
                            <div class="text-muted">${escapeHtml(st.address)}</div>
                        </td>
                        <td>${escapeHtml(st.city)}, ${escapeHtml(st.state)}</td>
                        <td><span class="badge ${verBadge}">${escapeHtml(st.verificationStatus)}</span></td>
                        <td>
                            <select class="form-select form-select-sm" style="width:auto;" onchange="window.OwnerDash.setOpStatus(${st.id}, this.value)">
                                <option value="ACTIVE" ${st.operationalStatus === "ACTIVE" ? "selected" : ""}>ACTIVE</option>
                                <option value="TEMPORARILY_CLOSED" ${st.operationalStatus === "TEMPORARILY_CLOSED" ? "selected" : ""}>TEMPORARILY_CLOSED</option>
                                <option value="INACTIVE" ${st.operationalStatus === "INACTIVE" ? "selected" : ""}>INACTIVE</option>
                            </select>
                        </td>
                        <td>${st.availableChargers} / ${st.totalChargers}</td>
                        <td class="text-nowrap">
                            <button type="button" class="btn btn-sm btn-outline-secondary" onclick="window.OwnerDash.openEditStation(${st.id})">
                                Edit
                            </button>
                            <button type="button" class="btn btn-sm btn-outline-primary" onclick="window.OwnerDash.openConnectors(${st.id}, '${escapeHtml(st.stationName)}')">
                                Connectors &amp; Photos
                            </button>
                            <a href="/stations/${st.id}" class="btn btn-sm btn-outline-success">View</a>
                        </td>
                    </tr>`;
            }).join("");
        } catch (err) {
            tbody.innerHTML = `<tr><td colspan="6" class="text-danger">${escapeHtml(err.message)}</td></tr>`;
        }
    }

    async function loadOwnerBookings() {
        const tbody = document.getElementById("ownerBookingsBody");
        try {
            const res = await apiFetch("/api/owner/bookings");
            const bookings = res.data || [];
            document.getElementById("statOwnerBookings").textContent = bookings.length;

            if (bookings.length === 0) {
                tbody.innerHTML = '<tr><td colspan="7" class="text-center text-muted py-4">No slot reservations yet.</td></tr>';
                return;
            }
            tbody.innerHTML = bookings.map(b => `
                <tr>
                    <td class="fw-semibold">${escapeHtml(b.bookingReference)}</td>
                    <td>${escapeHtml(b.stationName)}</td>
                    <td>${escapeHtml(b.userName)}<br><span class="text-muted">${escapeHtml(b.userEmail)}</span></td>
                    <td>${escapeHtml(b.connectorType)} (${b.powerKw} kW)</td>
                    <td>${escapeHtml(b.startTime.replace("T", " ").slice(0, 16))} (${b.durationMinutes}m)</td>
                    <td><span class="badge bg-secondary">${escapeHtml(b.bookingStatus)}</span></td>
                    <td>
                        ${b.bookingStatus === "CONFIRMED"
                            ? `<button type="button" class="btn btn-sm btn-outline-success" onclick="window.OwnerDash.completeBooking(${b.id})">Complete</button>`
                            : "-"}
                    </td>
                </tr>
            `).join("");
        } catch (err) {
            tbody.innerHTML = `<tr><td colspan="7" class="text-danger">${escapeHtml(err.message)}</td></tr>`;
        }
    }

    async function setOpStatus(stationId, operationalStatus) {
        try {
            await apiFetch(`/api/owner/stations/${stationId}/operational-status`, {
                method: "PUT",
                body: JSON.stringify({ operationalStatus })
            });
            loadOwnerStations();
        } catch (err) {
            alert(err.message);
        }
    }

    async function openConnectors(stationId, name) {
        activeStationId = stationId;
        document.getElementById("manageConnTitle").textContent = `Manage: ${name}`;
        document.getElementById("ownerModalFeedback").textContent = "";
        const modal = new bootstrap.Modal(document.getElementById("manageConnectorsModal"));
        modal.show();
        await refreshModalConnectors();
    }

    async function refreshModalConnectors() {
        const box = document.getElementById("ownerConnectorsList");
        const res = await apiFetch(`/api/stations/${activeStationId}/connectors`);
        const list = res.data || [];
        if (list.length === 0) {
            box.innerHTML = '<div class="text-muted">No connectors added yet.</div>';
            return;
        }
        box.innerHTML = list.map(c => `
            <div class="border rounded p-2 d-flex flex-wrap justify-content-between align-items-center gap-2">
                <div>
                    <strong>${escapeHtml(c.connectorType)}</strong> (${escapeHtml(c.chargingType)} • ${c.powerKw} kW • Qty: ${c.quantity}${c.pricePerKwh != null ? ` • &#8377;${c.pricePerKwh}/kWh` : ""})
                </div>
                <div class="d-flex align-items-center gap-2">
                    <select id="connStatus_${c.id}" class="form-select form-select-sm" style="width:auto;">
                        <option value="AVAILABLE" ${c.availabilityStatus === "AVAILABLE" ? "selected" : ""}>AVAILABLE</option>
                        <option value="OCCUPIED" ${c.availabilityStatus === "OCCUPIED" ? "selected" : ""}>OCCUPIED</option>
                        <option value="MAINTENANCE" ${c.availabilityStatus === "MAINTENANCE" ? "selected" : ""}>MAINTENANCE</option>
                        <option value="UNAVAILABLE" ${c.availabilityStatus === "UNAVAILABLE" ? "selected" : ""}>UNAVAILABLE</option>
                    </select>
                    <input type="number" id="connUnits_${c.id}" class="form-control form-control-sm" style="width:70px;" min="0" max="${c.quantity}" value="${c.availableUnits}">
                    <button type="button" class="btn btn-sm btn-ev-primary" onclick="window.OwnerDash.updateConnAvail(${c.id})">Update</button>
                </div>
            </div>
        `).join("");
    }

    async function updateConnAvail(connectorId) {
        const status = document.getElementById(`connStatus_${connectorId}`).value;
        const availableUnits = Number(document.getElementById(`connUnits_${connectorId}`).value);
        const fb = document.getElementById("ownerModalFeedback");
        try {
            await apiFetch(`/api/connectors/${connectorId}/availability`, {
                method: "PUT",
                body: JSON.stringify({ status, availableUnits })
            });
            fb.className = "small text-success";
            fb.textContent = "Connector availability updated!";
            loadOwnerStations();
        } catch (err) {
            fb.className = "small text-danger";
            fb.textContent = err.message;
        }
    }

    async function completeBooking(bookingId) {
        await apiFetch(`/api/owner/bookings/${bookingId}/complete`, { method: "PUT" });
        loadOwnerBookings();
    }

    document.getElementById("btnOpenNewStation").addEventListener("click", openCreateStation);

    document.getElementById("stationForm").addEventListener("submit", async (e) => {
        e.preventDefault();
        const is24 = document.getElementById("st24x7").checked;
        const openVal = document.getElementById("stOpen").value;
        const closeVal = document.getElementById("stClose").value;

        const payload = {
            stationName: document.getElementById("stName").value,
            operatorName: document.getElementById("stOperator").value,
            address: document.getElementById("stAddress").value,
            area: document.getElementById("stArea").value,
            city: document.getElementById("stCity").value,
            state: document.getElementById("stState").value,
            postalCode: document.getElementById("stPin").value,
            latitude: Number(document.getElementById("stLat").value),
            longitude: Number(document.getElementById("stLng").value),
            contactPhone: document.getElementById("stPhone").value,
            contactEmail: document.getElementById("stEmail").value,
            description: document.getElementById("stDesc").value,
            open24x7: is24,
            openingTime: is24 || !openVal ? null : (openVal.length === 5 ? openVal + ":00" : openVal),
            closingTime: is24 || !closeVal ? null : (closeVal.length === 5 ? closeVal + ":00" : closeVal),
            reservationSupported: document.getElementById("stReservable").checked
        };

        try {
            if (editingStationId) {
                await apiFetch(`/api/owner/stations/${editingStationId}`, { method: "PUT", body: JSON.stringify(payload) });
                showStationFeedback("Station details updated successfully!", "success");
            } else {
                payload.connectors = [{
                    connectorType: document.getElementById("cnType").value,
                    chargingType: document.getElementById("cnChargeType").value,
                    powerKw: Number(document.getElementById("cnPower").value),
                    quantity: Number(document.getElementById("cnQty").value),
                    pricePerKwh: Number(document.getElementById("cnPrice").value || 0),
                    reservationSupported: document.getElementById("stReservable").checked,
                    initialStatus: "AVAILABLE"
                }];
                await apiFetch("/api/owner/stations", { method: "POST", body: JSON.stringify(payload) });
                showStationFeedback("Station submitted for administrator approval!", "success");
            }
            loadOwnerStations();
        } catch (err) {
            showStationFeedback(err.message, "danger");
        }
    });

    document.getElementById("addConnectorForm").addEventListener("submit", async (e) => {
        e.preventDefault();
        if (!activeStationId) return;
        const fb = document.getElementById("ownerModalFeedback");
        try {
            await apiFetch(`/api/owner/stations/${activeStationId}/connectors`, {
                method: "POST",
                body: JSON.stringify({
                    connectorType: document.getElementById("addCnType").value,
                    chargingType: document.getElementById("addCnChargeType").value,
                    powerKw: Number(document.getElementById("addCnPower").value),
                    quantity: Number(document.getElementById("addCnQty").value),
                    pricePerKwh: Number(document.getElementById("addCnPrice").value || 0),
                    reservationSupported: document.getElementById("addCnReservable").checked,
                    initialStatus: "AVAILABLE"
                })
            });
            fb.className = "small text-success";
            fb.textContent = "New connector added!";
            await refreshModalConnectors();
            loadOwnerStations();
        } catch (err) {
            fb.className = "small text-danger";
            fb.textContent = err.message;
        }
    });

    document.getElementById("uploadImageForm").addEventListener("submit", async (e) => {
        e.preventDefault();
        if (!activeStationId) return;
        const fileInput = document.getElementById("stationImgFile");
        const formData = new FormData();
        formData.append("file", fileInput.files[0]);
        formData.append("primary", "true");
        const fb = document.getElementById("ownerModalFeedback");
        try {
            await apiFetch(`/api/owner/stations/${activeStationId}/images`, {
                method: "POST",
                body: formData
            });
            fb.className = "small text-success";
            fb.textContent = "Photo uploaded!";
            e.target.reset();
        } catch (err) {
            fb.className = "small text-danger";
            fb.textContent = err.message;
        }
    });

    window.OwnerDash = { setOpStatus, openEditStation, openConnectors, updateConnAvail, completeBooking };
    document.addEventListener("DOMContentLoaded", loadOwnerDashboard);
})();
