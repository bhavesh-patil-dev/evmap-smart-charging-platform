(function () {
    const { apiFetch, escapeHtml } = window.EVMap;

    const INDIA_DEFAULT = { lat: 19.0760, lng: 73.8567, zoom: 7 };
    let map;
    let markerCluster;
    let userMarker = null;
    let radiusCircle = null;
    let routeLayer = null;

    let userLocation = null;
    let watchId = null;
    let selectedStationId = null;
    let currentStations = [];
    const markerByStationId = new Map();

    const searchInput = document.getElementById("mapSearchInput");
    const radiusSelect = document.getElementById("radiusSelect");
    const listContainer = document.getElementById("stationListContainer");
    const resultsCountLabel = document.getElementById("resultsCountLabel");
    const locationAlert = document.getElementById("locationAlert");
    const btnUseLocation = document.getElementById("btnUseLocation");
    const btnStopTracking = document.getElementById("btnStopTracking");

    function initMap() {
        map = L.map("evLeafletMap", { zoomControl: true }).setView([INDIA_DEFAULT.lat, INDIA_DEFAULT.lng], INDIA_DEFAULT.zoom);

        L.tileLayer("https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png", {
            maxZoom: 19,
            attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors'
        }).addTo(map);

        markerCluster = L.markerClusterGroup({
            chunkedLoading: true,
            maxClusterRadius: 45
        });
        map.addLayer(markerCluster);

        const initialStationId = document.getElementById("initialStationId")?.value;
        if (initialStationId) {
            selectedStationId = Number(initialStationId);
        }

        bindEvents();
        loadStations();

        // Refresh availability cleanly every 30s without full page reload
        setInterval(() => {
            if (!document.hidden) {
                loadStations(true);
            }
        }, 30000);
    }

    function bindEvents() {
        document.getElementById("btnSearchStations").addEventListener("click", () => loadStations());
        document.getElementById("btnApplyFilters").addEventListener("click", () => loadStations());
        document.getElementById("btnLoadVisibleArea").addEventListener("click", loadVisibleAreaStations);

        document.getElementById("btnResetFilters").addEventListener("click", () => {
            searchInput.value = "";
            document.getElementById("filterChargingType").value = "";
            document.getElementById("filterSpeedTier").value = "";
            document.getElementById("filterConnectorType").value = "";
            document.getElementById("filterMinPower").value = "";
            document.getElementById("filterMaxPrice").value = "";
            document.getElementById("filterAvailableOnly").checked = false;
            document.getElementById("filterOpenNow").checked = false;
            document.getElementById("filterReservationOnly").checked = false;
            document.getElementById("sortBySelect").value = "distance";
            loadStations();
        });

        let debounceTimer;
        searchInput.addEventListener("input", () => {
            clearTimeout(debounceTimer);
            debounceTimer = setTimeout(() => loadStations(), 400);
        });

        radiusSelect.addEventListener("change", () => {
            if (userLocation) {
                drawRadiusCircle();
                loadNearbyStations();
            }
        });

        btnUseLocation.addEventListener("click", startLocationTracking);
        btnStopTracking.addEventListener("click", stopLocationTracking);
        document.getElementById("btnClearRoute").addEventListener("click", clearRoute);

        const workspace = document.getElementById("mapWorkspace");
        const btnViewMap = document.getElementById("btnViewMap");
        const btnViewList = document.getElementById("btnViewList");
        if (btnViewMap && btnViewList) {
            btnViewMap.addEventListener("click", () => {
                workspace.classList.remove("mobile-show-list");
                workspace.classList.add("mobile-show-map");
                btnViewMap.classList.add("active");
                btnViewList.classList.remove("active");
                setTimeout(() => map.invalidateSize(), 150);
            });
            btnViewList.addEventListener("click", () => {
                workspace.classList.remove("mobile-show-map");
                workspace.classList.add("mobile-show-list");
                btnViewList.classList.add("active");
                btnViewMap.classList.remove("active");
            });
        }
    }

    function buildFilterParams() {
        const params = new URLSearchParams();
        const q = searchInput.value.trim();
        if (q) params.set("query", q);

        const chargingType = document.getElementById("filterChargingType").value;
        const speedTier = document.getElementById("filterSpeedTier").value;
        const connectorType = document.getElementById("filterConnectorType").value;
        const minPower = document.getElementById("filterMinPower").value;
        const maxPrice = document.getElementById("filterMaxPrice").value;
        const sortBy = document.getElementById("sortBySelect").value;

        if (chargingType) params.set("chargingType", chargingType);
        if (speedTier) params.set("speedTier", speedTier);
        if (connectorType) params.set("connectorType", connectorType);
        if (minPower) params.set("minPowerKw", minPower);
        if (maxPrice) params.set("maxPricePerKwh", maxPrice);
        if (document.getElementById("filterAvailableOnly").checked) params.set("availableOnly", "true");
        if (document.getElementById("filterOpenNow").checked) params.set("openNow", "true");
        if (document.getElementById("filterReservationOnly").checked) params.set("reservationOnly", "true");
        if (sortBy) params.set("sortBy", sortBy);

        if (userLocation) {
            params.set("userLat", userLocation.lat);
            params.set("userLng", userLocation.lng);
        }
        return params;
    }

    async function loadStations(silent = false) {
        if (!silent) {
            listContainer.innerHTML = '<div class="text-center py-4 text-muted"><div class="spinner-border spinner-border-sm text-success me-2"></div>Searching stations...</div>';
        }
        try {
            if (userLocation && !searchInput.value.trim()) {
                await loadNearbyStations(silent);
                return;
            }
            const params = buildFilterParams();
            params.set("size", "100");
            const res = await apiFetch(`/api/stations/search?${params.toString()}`);
            const stations = (res.data && res.data.content) ? res.data.content : [];
            renderStations(stations, !silent);
        } catch (err) {
            renderErrorState(err.message);
        }
    }

    async function loadNearbyStations(silent = false) {
        if (!userLocation) return;
        const params = buildFilterParams();
        params.set("lat", userLocation.lat);
        params.set("lng", userLocation.lng);
        params.set("radiusKm", radiusSelect.value || "25");
        try {
            const res = await apiFetch(`/api/stations/nearby?${params.toString()}`);
            renderStations(res.data || [], !silent);
        } catch (err) {
            renderErrorState(err.message);
        }
    }

    async function loadVisibleAreaStations() {
        const bounds = map.getBounds();
        const params = buildFilterParams();
        params.set("minLat", bounds.getSouth());
        params.set("maxLat", bounds.getNorth());
        params.set("minLng", bounds.getWest());
        params.set("maxLng", bounds.getEast());
        try {
            const res = await apiFetch(`/api/stations/bbox?${params.toString()}`);
            renderStations(res.data || [], false);
        } catch (err) {
            renderErrorState(err.message);
        }
    }

    function startLocationTracking() {
        hideLocationAlert();
        if (!navigator.geolocation) {
            showLocationAlert("Geolocation is not supported by your browser. Please search manually by city or PIN code.");
            return;
        }
        btnUseLocation.disabled = true;
        btnUseLocation.innerHTML = '<span class="spinner-border spinner-border-sm me-1"></span>Locating...';

        navigator.geolocation.getCurrentPosition(
            (pos) => {
                btnUseLocation.disabled = false;
                btnUseLocation.innerHTML = '<i class="bi bi-crosshair me-1"></i>Location Active';
                btnStopTracking.classList.remove("d-none");
                onPositionReceived(pos, true);

                if (watchId === null) {
                    watchId = navigator.geolocation.watchPosition(
                        (p) => onPositionReceived(p, false),
                        () => {},
                        { enableHighAccuracy: true, maximumAge: 15000, timeout: 15000 }
                    );
                }
            },
            (err) => {
                btnUseLocation.disabled = false;
                btnUseLocation.innerHTML = '<i class="bi bi-crosshair me-1"></i>Use My Location';
                let msg = "Unable to detect your location. Please search manually by city, area, or PIN code.";
                if (err.code === err.PERMISSION_DENIED) {
                    msg = "Location permission denied. You can still search stations manually by city, area, or PIN code.";
                }
                showLocationAlert(msg);
            },
            { enableHighAccuracy: true, timeout: 10000 }
        );
    }

    function stopLocationTracking() {
        if (watchId !== null) {
            navigator.geolocation.clearWatch(watchId);
            watchId = null;
        }
        userLocation = null;
        if (userMarker) { map.removeLayer(userMarker); userMarker = null; }
        if (radiusCircle) { map.removeLayer(radiusCircle); radiusCircle = null; }
        btnStopTracking.classList.add("d-none");
        btnUseLocation.innerHTML = '<i class="bi bi-crosshair me-1"></i>Use My Location';
        loadStations();
    }

    function onPositionReceived(pos, shouldCenter) {
        userLocation = { lat: pos.coords.latitude, lng: pos.coords.longitude };
        if (!userMarker) {
            const icon = L.divIcon({ className: "", html: '<div class="user-location-dot"></div>', iconSize: [16, 16], iconAnchor: [8, 8] });
            userMarker = L.marker([userLocation.lat, userLocation.lng], { icon }).addTo(map).bindPopup("Your Current Location");
        } else {
            userMarker.setLatLng([userLocation.lat, userLocation.lng]);
        }
        drawRadiusCircle();
        if (shouldCenter) {
            map.setView([userLocation.lat, userLocation.lng], 12);
            loadNearbyStations();
        }
    }

    function drawRadiusCircle() {
        if (!userLocation) return;
        const radiusMeters = Number(radiusSelect.value || 25) * 1000;
        if (radiusCircle) map.removeLayer(radiusCircle);
        radiusCircle = L.circle([userLocation.lat, userLocation.lng], {
            radius: radiusMeters,
            color: "#10b981",
            fillColor: "#10b981",
            fillOpacity: 0.07,
            weight: 1.5
        }).addTo(map);
    }

    function renderStations(stations, adjustBounds) {
        currentStations = stations;
        markerCluster.clearLayers();
        markerByStationId.clear();

        resultsCountLabel.textContent = `${stations.length} charging station${stations.length === 1 ? "" : "s"} found`;

        if (stations.length === 0) {
            listContainer.innerHTML = `
                <div class="text-center py-5 text-muted small">
                    <i class="bi bi-search fs-2 d-block mb-2"></i>
                    No charging stations matched your search or filters.<br>
                    Try increasing the radius or clearing filters.
                </div>`;
            return;
        }

        const bounds = [];
        listContainer.innerHTML = "";

        stations.forEach((st) => {
            const lat = Number(st.latitude);
            const lng = Number(st.longitude);
            bounds.push([lat, lng]);

            const isSelected = selectedStationId === st.id;
            const marker = L.marker([lat, lng], {
                icon: createStationIcon(isSelected ? "SELECTED" : st.aggregateAvailabilityStatus)
            });
            marker.bindPopup(buildPopupHtml(st), { maxWidth: 310 });
            marker.on("click", () => selectStation(st.id, false));
            markerCluster.addLayer(marker);
            markerByStationId.set(st.id, marker);

            const card = document.createElement("div");
            card.className = `station-list-card ${isSelected ? "selected" : ""}`;
            card.dataset.stationId = st.id;
            card.innerHTML = buildListCardHtml(st);
            card.addEventListener("click", () => selectStation(st.id, true));
            listContainer.appendChild(card);
        });

        if (adjustBounds && !userLocation && bounds.length > 0) {
            map.fitBounds(bounds, { padding: [40, 40], maxZoom: 13 });
        }
        if (selectedStationId && markerByStationId.has(selectedStationId)) {
            const m = markerByStationId.get(selectedStationId);
            m.openPopup();
        }
    }

    function createStationIcon(statusKey) {
        const cls = `ev-marker-${statusKey || "UNKNOWN"}`;
        return L.divIcon({
            className: "",
            html: `<div class="ev-marker-pin ${cls}"><i class="bi bi-lightning-charge-fill"></i></div>`,
            iconSize: [28, 28],
            iconAnchor: [14, 28],
            popupAnchor: [0, -26]
        });
    }

    function selectStation(stationId, panToMarker) {
        selectedStationId = stationId;
        document.querySelectorAll(".station-list-card").forEach((el) => {
            el.classList.toggle("selected", Number(el.dataset.stationId) === stationId);
        });
        currentStations.forEach((st) => {
            const m = markerByStationId.get(st.id);
            if (m) {
                m.setIcon(createStationIcon(st.id === stationId ? "SELECTED" : st.aggregateAvailabilityStatus));
            }
        });
        const marker = markerByStationId.get(stationId);
        if (marker && panToMarker) {
            markerCluster.zoomToShowLayer(marker, () => {
                map.panTo(marker.getLatLng());
                marker.openPopup();
            });
        }
    }

    function buildListCardHtml(st) {
        const distBadge = st.distanceKm != null ? `<span class="badge bg-primary-subtle text-primary">${st.distanceKm} km</span>` : "";
        const demoBadge = st.demo ? '<span class="demo-pill ms-1">DEMO</span>' : "";
        const priceText = st.minPricePerKwh != null ? `&#8377;${st.minPricePerKwh}/kWh` : "Price N/A";
        const speedText = st.maxPowerKw != null ? `${st.maxPowerKw} kW` : "N/A";
        const statusBadge = `<span class="badge badge-status-${escapeHtml(st.aggregateAvailabilityStatus)}">${escapeHtml(st.aggregateAvailabilityStatus)}</span>`;

        return `
            <div class="d-flex justify-content-between align-items-start gap-2 mb-1">
                <div class="fw-bold small">${escapeHtml(st.stationName)} ${demoBadge}</div>
                ${statusBadge}
            </div>
            <div class="text-muted small mb-1">${escapeHtml(st.address)}, ${escapeHtml(st.city)}</div>
            <div class="d-flex flex-wrap gap-2 small text-secondary mb-1">
                <span><i class="bi bi-plug me-1"></i>${st.availableChargers}/${st.totalChargers} free</span>
                <span><i class="bi bi-lightning me-1"></i>${escapeHtml(speedText)}</span>
                <span><i class="bi bi-currency-rupee"></i>${priceText}</span>
                ${distBadge}
            </div>
            <div class="d-flex justify-content-between align-items-center small">
                <span class="text-muted" style="font-size:0.74rem;">${escapeHtml(st.availabilitySourceLabel)}</span>
                <a href="/stations/${st.id}" class="text-success fw-semibold text-decoration-none" onclick="event.stopPropagation()">Details &rarr;</a>
            </div>
        `;
    }

    function buildPopupHtml(st) {
        const hours = st.open24x7 ? "Open 24x7"
            : (st.openingTime && st.closingTime ? `${st.openingTime.slice(0, 5)} - ${st.closingTime.slice(0, 5)}` : "Hours not listed");
        const price = st.minPricePerKwh != null ? `&#8377;${st.minPricePerKwh}/kWh` : "Not provided";
        const connectors = (st.connectorTypes || []).join(", ") || "N/A";
        const dist = st.distanceKm != null ? `<div><strong>Distance:</strong> ${st.distanceKm} km</div>` : "";
        const demoBadge = st.demo ? '<span class="demo-pill ms-1">DEMO</span>' : "";
        const bookBtn = st.reservationSupported
            ? `<a href="/booking/${st.id}" class="btn btn-sm btn-ev-primary">Book Slot</a>`
            : "";

        return `
            <div style="min-width:240px;">
                <div class="fw-bold mb-1">${escapeHtml(st.stationName)} ${demoBadge}</div>
                <div class="text-muted small mb-2">${escapeHtml(st.address)}, ${escapeHtml(st.city)}</div>
                <div class="small mb-2">
                    <span class="badge badge-status-${escapeHtml(st.aggregateAvailabilityStatus)}">${escapeHtml(st.aggregateAvailabilityStatus)}</span>
                    <span class="text-muted ms-1">(${escapeHtml(st.availabilitySourceLabel)})</span>
                </div>
                <div class="small mb-2">
                    <div><strong>Chargers:</strong> ${st.availableChargers} / ${st.totalChargers} available</div>
                    <div><strong>Max Speed:</strong> ${st.maxPowerKw != null ? st.maxPowerKw + " kW" : "N/A"}</div>
                    <div><strong>Connectors:</strong> ${escapeHtml(connectors)}</div>
                    <div><strong>Price:</strong> ${price}</div>
                    <div><strong>Hours:</strong> ${escapeHtml(hours)}</div>
                    ${dist}
                </div>
                <div class="d-flex flex-wrap gap-1">
                    <a href="/stations/${st.id}" class="btn btn-sm btn-outline-success">View Details</a>
                    <button type="button" class="btn btn-sm btn-outline-primary" onclick="window.EVMapMap.routeToStation(${st.id})">Get Directions</button>
                    ${bookBtn}
                </div>
            </div>
        `;
    }

    async function routeToStation(stationId) {
        const st = currentStations.find((s) => s.id === stationId);
        if (!st) return;

        const destLat = Number(st.latitude);
        const destLng = Number(st.longitude);
        const externalUrl = `https://www.openstreetmap.org/directions?to=${destLat}%2C${destLng}`;
        document.getElementById("externalNavLink").href = externalUrl;
        document.getElementById("routeTitle").textContent = `Route to ${st.stationName}`;
        const banner = document.getElementById("routeBanner");
        const routeMeta = document.getElementById("routeMeta");
        banner.classList.remove("d-none");

        if (!userLocation) {
            routeMeta.textContent = "Enable 'Use My Location' to draw live route on map, or click Navigate for external directions.";
            return;
        }

        routeMeta.textContent = "Calculating driving route...";
        try {
            const res = await apiFetch(`/api/routing/route?fromLat=${userLocation.lat}&fromLng=${userLocation.lng}&toLat=${destLat}&toLng=${destLng}`);
            const route = res.data;
            if (routeLayer) map.removeLayer(routeLayer);

            if (route && route.coordinates && route.coordinates.length > 0) {
                const latLngs = route.coordinates.map((pt) => [pt[0], pt[1]]);
                routeLayer = L.polyline(latLngs, { color: "#2563eb", weight: 5, opacity: 0.85 }).addTo(map);
                map.fitBounds(routeLayer.getBounds(), { padding: [50, 50] });
                routeMeta.textContent = `${route.distanceKm} km • approx. ${route.durationMinutes} min (${route.provider})`;
            } else {
                routeMeta.textContent = `Straight-line distance: ${route.distanceKm} km (OSRM unavailable; use external Navigate button)`;
            }
        } catch (err) {
            routeMeta.textContent = "Route service unavailable right now. Use external Navigate button.";
        }
    }

    function clearRoute() {
        if (routeLayer) {
            map.removeLayer(routeLayer);
            routeLayer = null;
        }
        document.getElementById("routeBanner").classList.add("d-none");
    }

    function showLocationAlert(msg) {
        locationAlert.textContent = msg;
        locationAlert.classList.remove("d-none");
    }

    function hideLocationAlert() {
        locationAlert.classList.add("d-none");
    }

    function renderErrorState(msg) {
        listContainer.innerHTML = `
            <div class="alert alert-danger m-2 small">
                <i class="bi bi-exclamation-triangle me-1"></i>${escapeHtml(msg)}
            </div>`;
    }

    window.EVMapMap = { routeToStation };
    document.addEventListener("DOMContentLoaded", initMap);
})();
