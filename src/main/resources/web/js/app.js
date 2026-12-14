/**
 * RideRadar - Frontend Application Logic (Vanilla JavaScript)
 * 
 * Professional Mobility Intelligence Engine:
 * - Strict authentication session tokens (Bearer auth & cookie)
 * - Automated OSRM road distance routing (zero distance guessing)
 * - Interactive Leaflet.js map with OpenStreetMap road corridor geometry
 * - Clean commercial card designs with SVG vehicle icons & tariff breakdowns
 * - Full Light / Dark mode persistence
 * - Multi-page navigation & MySQL history integration
 */

document.addEventListener("DOMContentLoaded", () => {
    // Application State
    let currentEstimates = [];
    let currentSearch = null;
    let selectedCategory = "ALL";
    let currentUser = null;
    let authToken = null;
    let map = null;
    let routeLayer = null;
    let pickupMarker = null;
    let dropMarker = null;

    // DOM Elements - Navigation & Theme
    const themeToggleBtn = document.getElementById("theme-toggle-btn");
    const themeIcon = document.getElementById("theme-icon");
    const mobileNavToggle = document.getElementById("mobile-nav-toggle");
    const siteNavigation = document.getElementById("site-navigation");
    const userProfileBadge = document.getElementById("user-profile-badge");
    const navUsername = document.getElementById("nav-username");
    const logoutBtn = document.getElementById("logout-btn");
    const openAuthBtn = document.getElementById("open-auth-btn");

    // DOM Elements - Search Form
    const searchForm = document.getElementById("fare-search-form");
    const pickupInput = document.getElementById("pickup-input");
    const dropInput = document.getElementById("drop-input");
    const swapBtn = document.getElementById("swap-locations-btn");
    const surgeSelect = document.getElementById("surge-select");
    const categoryTabs = document.querySelectorAll(".cat-tab");
    
    // DOM Elements - Results & Map
    const loadingSpinner = document.getElementById("loading-spinner");
    const resultsSection = document.getElementById("results-section");
    const fareCardsGrid = document.getElementById("fare-cards-grid");
    
    const routeTitle = document.getElementById("result-route-title");
    const metaDistance = document.getElementById("meta-distance");
    const metaDistanceSource = document.getElementById("meta-distance-source");
    const metaDuration = document.getElementById("meta-duration");
    const metaSurge = document.getElementById("meta-surge");
    const savingsAmount = document.getElementById("savings-amount");
    const savingsText = document.getElementById("savings-text");
    
    const sortButtons = document.querySelectorAll(".btn-sort");

    // DOM Elements - History Page
    const historyPageList = document.getElementById("history-page-list");
    const historySearchFilter = document.getElementById("history-search-filter");
    const refreshHistoryBtn = document.getElementById("refresh-history-btn");
    const favouriteRoutesList = document.getElementById("favourite-routes-list");
    const saveFavouriteBtn = document.getElementById("save-favourite-btn");
    let allHistoryRecords = [];

    // DOM Elements - Fare Breakdown Modal
    const breakdownModal = document.getElementById("breakdown-modal");
    const closeBreakdownBtn = document.getElementById("close-breakdown-btn");
    const modalProviderTitle = document.getElementById("modal-provider-title");
    const modalBreakdownContent = document.getElementById("modal-breakdown-content");

    // Initialize Theme
    initTheme();

    // Mobile navigation keeps all existing links available without crowding
    // the header on phones and small tablets.
    if (mobileNavToggle && siteNavigation) {
        mobileNavToggle.addEventListener("click", () => {
            const isOpen = siteNavigation.classList.toggle("open");
            mobileNavToggle.setAttribute("aria-expanded", String(isOpen));
            mobileNavToggle.setAttribute("aria-label", isOpen ? "Close navigation" : "Open navigation");
            mobileNavToggle.textContent = isOpen ? "×" : "☰";
        });
        siteNavigation.querySelectorAll("a").forEach(link => {
            link.addEventListener("click", () => {
                siteNavigation.classList.remove("open");
                mobileNavToggle.setAttribute("aria-expanded", "false");
                mobileNavToggle.setAttribute("aria-label", "Open navigation");
                mobileNavToggle.textContent = "☰";
            });
        });
    }

    // Initialize User Session
    initUserSession();

    // Initialize Leaflet Map (if on compare page)
    initMap();

    // Load History (if on history page)
    if (historyPageList) {
        loadSearchHistory();
    }
    if (favouriteRoutesList) {
        loadFavouriteRoutes();
    }

    // Auto-fill from URL parameters (e.g. /compare?pickup=...&drop=...)
    const urlParams = new URLSearchParams(window.location.search);
    const paramPickup = urlParams.get("pickup");
    const paramDrop = urlParams.get("drop");
    if (paramPickup && pickupInput) {
        pickupInput.value = paramPickup;
    }
    if (paramDrop && dropInput) {
        dropInput.value = paramDrop;
    }
    if (paramPickup && paramDrop && searchForm) {
        setTimeout(() => {
            searchForm.dispatchEvent(new Event("submit"));
        }, 350);
    }

    // ---------------- 1. Theme Management ----------------
    function initTheme() {
        const savedTheme = localStorage.getItem("rideradar_theme") || "dark";
        setTheme(savedTheme);

        if (themeToggleBtn) {
            themeToggleBtn.addEventListener("click", () => {
                const currentTheme = document.documentElement.getAttribute("data-theme") || "dark";
                const newTheme = currentTheme === "dark" ? "light" : "dark";
                setTheme(newTheme);
            });
        }
    }

    function setTheme(theme) {
        document.documentElement.setAttribute("data-theme", theme);
        localStorage.setItem("rideradar_theme", theme);
        if (themeIcon) {
            themeIcon.textContent = theme === "dark" ? "🌙" : "☀️";
        }
    }

    // ---------------- 2. Authentication & Session ----------------
    function initUserSession() {
        authToken = localStorage.getItem("rr_token");
        const storedUser = localStorage.getItem("rideradar_user");
        if (storedUser) {
            try {
                currentUser = JSON.parse(storedUser);
            } catch (e) {
                currentUser = null;
            }
        }

        updateAuthUI();

        // If on a protected page without auth, redirect
        const path = window.location.pathname;
        if ((path === "/compare" || path === "/compare.html" || path === "/history" || path === "/history.html") && !authToken) {
            redirectToLogin();
        }
    }

    function updateAuthUI() {
        if (currentUser && authToken) {
            if (openAuthBtn) openAuthBtn.classList.add("hidden");
            if (userProfileBadge) {
                userProfileBadge.classList.remove("hidden");
                if (navUsername) {
                    navUsername.textContent = currentUser.fullName || currentUser.email.split("@")[0];
                }
            }
        } else {
            if (openAuthBtn) openAuthBtn.classList.remove("hidden");
            if (userProfileBadge) userProfileBadge.classList.add("hidden");
        }
    }

    function redirectToLogin() {
        const currentLoc = window.location.pathname + window.location.search;
        window.location.href = "/login?redirect=" + encodeURIComponent(currentLoc);
    }

    function getAuthHeaders() {
        const headers = { "Content-Type": "application/json" };
        if (authToken) {
            headers["Authorization"] = "Bearer " + authToken;
        }
        return headers;
    }

    if (logoutBtn) {
        logoutBtn.addEventListener("click", async () => {
            if (authToken) {
                try {
                    await fetch("/api/auth/logout", {
                        method: "POST",
                        headers: getAuthHeaders()
                    });
                } catch (e) {
                    // Ignore network error on logout
                }
            }
            authToken = null;
            currentUser = null;
            localStorage.removeItem("rr_token");
            localStorage.removeItem("rideradar_user");
            document.cookie = "rr_token=; path=/; max-age=0";
            updateAuthUI();

            const path = window.location.pathname;
            if (path === "/compare" || path === "/compare.html" || path === "/history" || path === "/history.html") {
                window.location.href = "/login";
            } else {
                window.location.reload();
            }
        });
    }

    // ---------------- 3. Leaflet Map Engine ----------------
    function initMap() {
        const mapContainer = document.getElementById("route-map");
        if (!mapContainer || typeof L === "undefined") return;
        if (map) return; // Prevent double-initialisation

        // Default view: Center on Northern India (Delhi / Chandigarh corridor)
        map = L.map("route-map", {
            zoomControl: true,
            attributionControl: true,
            preferCanvas: true
        }).setView([28.6139, 77.2090], 6);

        // OpenStreetMap Tile Layer
        L.tileLayer("https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png", {
            maxZoom: 19,
            attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors'
        }).addTo(map);
    }

    function updateMapRoute(pickupCoords, dropCoords, geometryJson, pickupName, dropName) {
        if (!map || typeof L === "undefined") return;

        // Clear existing layers
        if (routeLayer) { map.removeLayer(routeLayer); routeLayer = null; }
        if (pickupMarker) { map.removeLayer(pickupMarker); pickupMarker = null; }
        if (dropMarker) { map.removeLayer(dropMarker); dropMarker = null; }

        const validPickup = pickupCoords && pickupCoords.length === 2 && !isNaN(pickupCoords[0]) && !isNaN(pickupCoords[1]);
        const validDrop   = dropCoords   && dropCoords.length   === 2 && !isNaN(dropCoords[0])   && !isNaN(dropCoords[1]);

        if (!validPickup || !validDrop) {
            console.warn("[RideRadar Map] Invalid coordinates — cannot render route.");
            return;
        }

        // Larger, clearly visible markers
        const greenIcon = L.divIcon({
            className: 'custom-map-marker',
            html: '<div style="background:#059669;width:18px;height:18px;border-radius:50%;border:3px solid #ffffff;box-shadow:0 2px 8px rgba(5,150,105,0.7);"></div>',
            iconSize: [18, 18],
            iconAnchor: [9, 9]
        });
        const redIcon = L.divIcon({
            className: 'custom-map-marker',
            html: '<div style="background:#dc2626;width:18px;height:18px;border-radius:50%;border:3px solid #ffffff;box-shadow:0 2px 8px rgba(220,38,38,0.7);"></div>',
            iconSize: [18, 18],
            iconAnchor: [9, 9]
        });

        pickupMarker = L.marker([pickupCoords[0], pickupCoords[1]], { icon: greenIcon })
            .addTo(map)
            .bindPopup('<strong style="font-size:13px;">📍 Origin</strong><br>' + (pickupName || 'Pickup'))
            .openPopup();

        dropMarker = L.marker([dropCoords[0], dropCoords[1]], { icon: redIcon })
            .addTo(map)
            .bindPopup('<strong style="font-size:13px;">🏁 Destination</strong><br>' + (dropName || 'Drop'));

        let bounds = null;

        // ── Route rendering ──────────────────────────────────────────────
        if (geometryJson) {
            try {
                let geoObj = (typeof geometryJson === "string") ? JSON.parse(geometryJson) : geometryJson;

                // OSRM returns a bare geometry object (type=LineString), NOT a Feature.
                // L.geoJSON() requires Feature or FeatureCollection — wrap it.
                if (geoObj && geoObj.type && geoObj.type !== "Feature" && geoObj.type !== "FeatureCollection") {
                    geoObj = { type: "Feature", geometry: geoObj, properties: {} };
                }

                routeLayer = L.geoJSON(geoObj, {
                    style: {
                        color: "#0284c7",
                        weight: 5,
                        opacity: 0.92,
                        lineJoin: "round",
                        lineCap: "round"
                    }
                }).addTo(map);

                const layerBounds = routeLayer.getBounds();
                if (layerBounds && layerBounds.isValid()) {
                    bounds = layerBounds;
                } else {
                    console.warn("[RideRadar Map] GeoJSON rendered but bounds invalid — using straight-line fallback.");
                }
            } catch (err) {
                console.warn("[RideRadar Map] GeoJSON parse error:", err);
            }
        }

        // Fallback: dashed straight line when OSRM geometry is unavailable
        if (!bounds) {
            const latlngs = [
                [pickupCoords[0], pickupCoords[1]],
                [dropCoords[0], dropCoords[1]]
            ];
            if (routeLayer) { map.removeLayer(routeLayer); }
            routeLayer = L.polyline(latlngs, {
                color: "#1d4ed8",
                weight: 4,
                opacity: 0.8,
                dashArray: "8, 10"
            }).addTo(map);
            bounds = L.latLngBounds(latlngs);
        }

        // Fit map to route — give the browser time to fully paint the results section
        const fitBounds = bounds;
        setTimeout(() => {
            map.invalidateSize();
            if (fitBounds && fitBounds.isValid()) {
                map.fitBounds(fitBounds, { padding: [60, 60], maxZoom: 14 });
            }
        }, 300);
    }

    // ---------------- 4. Form Interactions & Search ----------------

    // Swap pickup and drop inputs
    if (swapBtn && pickupInput && dropInput) {
        swapBtn.addEventListener("click", () => {
            const temp = pickupInput.value;
            pickupInput.value = dropInput.value;
            dropInput.value = temp;
        });
    }

    // Quick chips
    document.querySelectorAll(".chip").forEach(chip => {
        chip.addEventListener("click", () => {
            const target = chip.getAttribute("data-target");
            const val = chip.getAttribute("data-val");
            if (target === "pickup" && pickupInput) {
                pickupInput.value = val;
            } else if (target === "drop" && dropInput) {
                dropInput.value = val;
            }
        });
    });

    // Category Tabs
    categoryTabs.forEach(tab => {
        tab.addEventListener("click", () => {
            categoryTabs.forEach(t => t.classList.remove("active"));
            tab.classList.add("active");
            selectedCategory = tab.getAttribute("data-category");
            renderComparisonCards();
        });
    });

    // Sort buttons
    sortButtons.forEach(btn => {
        btn.addEventListener("click", () => {
            sortButtons.forEach(b => b.classList.remove("active"));
            btn.classList.add("active");
            const sortType = btn.getAttribute("data-sort");
            sortEstimates(sortType);
            renderComparisonCards();
        });
    });

    // Form Submit: Request a fare comparison from the backend.
    if (searchForm) {
        searchForm.addEventListener("submit", async (e) => {
            e.preventDefault();

            // Check authentication
            if (!authToken) {
                redirectToLogin();
                return;
            }

            const pickup = pickupInput.value.trim();
            const drop = dropInput.value.trim();
            const surge = surgeSelect ? parseFloat(surgeSelect.value) || 0.0 : 0.0;

            if (!pickup || !drop) {
                alert("Please provide both pickup and drop destinations.");
                return;
            }

            if (pickup.toLowerCase() === drop.toLowerCase()) {
                alert("Pickup and drop destinations cannot be the same.");
                return;
            }

            showLoading(true);

            try {
                const requestPayload = {
                    pickup: pickup,
                    drop: drop,
                    distanceKm: 0.0, // 0 triggers automated OSRM road distance routing
                    category: selectedCategory,
                    surge: surge
                };

                const response = await fetch("/api/compare", {
                    method: "POST",
                    headers: getAuthHeaders(),
                    body: JSON.stringify(requestPayload)
                });

                if (response.status === 401) {
                    authToken = null;
                    localStorage.removeItem("rr_token");
                    redirectToLogin();
                    return;
                }

                if (!response.ok) {
                    const err = await response.json();
                    throw new Error(err.error || "Failed to calculate cab fares.");
                }

                currentSearch = await response.json();
                currentEstimates = currentSearch.estimates || [];
                if (saveFavouriteBtn) {
                    saveFavouriteBtn.disabled = false;
                    saveFavouriteBtn.textContent = "Save Route";
                }

                sortEstimates("price");
                updateResultsSummary();
                renderComparisonCards();

                if (resultsSection) {
                    resultsSection.classList.remove("hidden");
                    resultsSection.scrollIntoView({ behavior: "smooth" });
                }

                // Invalidate Leaflet map size after the results section becomes visible.
                // requestAnimationFrame ensures the browser has painted the layout change;
                // the inner setTimeout gives any CSS transitions time to complete.
                requestAnimationFrame(() => {
                    setTimeout(() => { if (map) map.invalidateSize(); }, 200);
                });

            } catch (err) {
                alert("Routing Error: " + err.message);
            } finally {
                showLoading(false);
            }
        });
    }

    // ---------------- 5. Results & Commercial Fare Cards ----------------
    function updateResultsSummary() {
        if (!currentSearch) return;

        if (routeTitle) routeTitle.textContent = `${currentSearch.pickupLocation} ➔ ${currentSearch.dropLocation}`;
        if (metaDistance) metaDistance.textContent = `${currentSearch.distanceKm} km`;
        if (metaDuration) metaDuration.textContent = `${currentSearch.estimatedDurationMin} mins`;
        if (metaDistanceSource) metaDistanceSource.textContent = `(${currentSearch.distanceSource || 'OSRM Live'})`;

        let activeSurge = 1.0;
        if (currentEstimates.length > 0) {
            activeSurge = currentEstimates[0].surgeMultiplier || 1.0;
        }
        if (metaSurge) {
            metaSurge.textContent = activeSurge > 1.0 ? `${activeSurge.toFixed(2)}x (Peak Rush)` : "Normal (1.0x)";
        }

        calculateSavings();

        if (currentSearch.pickupCoordinates && currentSearch.dropCoordinates) {
            updateMapRoute(
                currentSearch.pickupCoordinates,
                currentSearch.dropCoordinates,
                currentSearch.routeGeometry,
                currentSearch.pickupLocation,
                currentSearch.dropLocation
            );
        }
    }

    function calculateSavings() {
        if (!savingsAmount || !savingsText) return;

        const visibleList = getFilteredEstimates();
        if (!visibleList || visibleList.length < 2) {
            savingsAmount.textContent = "₹0";
            savingsText.textContent = "Select another tier to compare options";
            return;
        }

        let maxPrice = -1;
        let minPrice = Infinity;
        let cheapestProvider = "";
        let expensiveProvider = "";

        visibleList.forEach(est => {
            if (est.totalFare > maxPrice) {
                maxPrice = est.totalFare;
                expensiveProvider = `${est.providerName} (${est.vehicleType})`;
            }
            if (est.totalFare < minPrice) {
                minPrice = est.totalFare;
                cheapestProvider = `${est.providerName} (${est.vehicleType})`;
            }
        });

        if (maxPrice > minPrice && minPrice > 0) {
            const savings = Math.round(maxPrice - minPrice);
            savingsAmount.textContent = `Save ₹${savings}`;
            savingsText.textContent = `Choosing ${cheapestProvider} over ${expensiveProvider}`;
        } else {
            savingsAmount.textContent = "Best Rates";
            savingsText.textContent = "Competitive pricing across all options";
        }
    }

    function getFilteredEstimates() {
        if (!currentEstimates) return [];
        if (selectedCategory === "ALL") return currentEstimates;

        return currentEstimates.filter(est => {
            const vt = (est.vehicleType || "").toLowerCase();
            if (selectedCategory === "BIKE") return vt.includes("bike") || vt.includes("moto");
            if (selectedCategory === "AUTO") return vt.includes("auto");
            if (selectedCategory === "CAB_ECONOMY") return vt.includes("mini") || vt.includes("go") || vt.includes("economy");
            if (selectedCategory === "CAB_PREMIUM") return vt.includes("sedan") || vt.includes("premier") || vt.includes("prime") || vt.includes("xl");
            return true;
        });
    }

    function sortEstimates(criteria) {
        if (!currentEstimates || currentEstimates.length === 0) return;

        if (criteria === "price") {
            currentEstimates.sort((a, b) => a.totalFare - b.totalFare);
        } else if (criteria === "time") {
            currentEstimates.sort((a, b) => a.estimatedTimeMin - b.estimatedTimeMin);
        } else if (criteria === "surge") {
            currentEstimates.sort((a, b) => a.surgeMultiplier - b.surgeMultiplier);
        }
    }

    function getVehicleIconPath(vehicleType) {
        const vt = (vehicleType || "").toLowerCase();
        if (vt.includes("bike") || vt.includes("moto")) return "/images/vehicles/bike.svg";
        if (vt.includes("auto")) return "/images/vehicles/auto.svg";
        if (vt.includes("premier") || vt.includes("prime") || vt.includes("sedan") || vt.includes("xl") || vt.includes("premium")) {
            return "/images/vehicles/premium.svg";
        }
        return "/images/vehicles/economy.svg";
    }

    function renderComparisonCards() {
        if (!fareCardsGrid) return;
        fareCardsGrid.innerHTML = "";
        const visibleEstimates = getFilteredEstimates();

        if (visibleEstimates.length === 0) {
            fareCardsGrid.innerHTML = `
                <div style="grid-column: 1/-1; text-align: center; padding: 48px; color: var(--text-muted); background: var(--bg-block); border: 1px solid var(--border-subtle); border-radius: var(--radius-md);">
                    <p style="font-size: 15px;">No available rides found for the selected category filter.</p>
                </div>
            `;
            return;
        }

        // Determine lowest fare in visible list for badge
        let lowestFare = Infinity;
        visibleEstimates.forEach(e => {
            if (e.totalFare < lowestFare) lowestFare = e.totalFare;
        });

        visibleEstimates.forEach(est => {
            const card = document.createElement("div");
            const isCheapest = Math.abs(est.totalFare - lowestFare) < 0.5;
            card.className = `commercial-fare-card ${isCheapest ? 'cheapest-option' : ''}`;
            const distanceRateText = Number.isFinite(est.perKmRate)
                ? `₹${est.perKmRate}/km`
                : `Distance: ₹${Number(est.distanceFare || 0).toFixed(2)}`;

            const providerClass = (est.providerName || "").toLowerCase();
            let brandColor = "#0284c7";
            let brandText = "UBER";
            let bookUrl = "https://m.uber.com/ul/?action=setPickup";

            if (providerClass.includes("ola")) {
                brandColor = "#84cc16";
                brandText = "OLA";
                bookUrl = "https://book.olacabs.com";
            } else if (providerClass.includes("rapido")) {
                brandColor = "#eab308";
                brandText = "RAPIDO";
                bookUrl = "https://www.rapido.bike";
            }

            const iconSrc = getVehicleIconPath(est.vehicleType);

            let badgeHtml = "";
            if (isCheapest) {
                badgeHtml = `<span class="cheapest-badge-pill">✓ Lowest Fare</span>`;
            } else if (est.badge && est.badge.includes("Fastest")) {
                badgeHtml = `<span class="cheapest-badge-pill" style="background: var(--brand-accent); color: #fff;">⚡ Fastest</span>`;
            }

            card.innerHTML = `
                <div>
                    <div class="card-header-row">
                        <div class="provider-brand-row">
                            <span class="provider-text-logo" style="color: ${brandColor};">${brandText}</span>
                            <div class="vehicle-desc-col">
                                <span class="provider-title">${est.providerName}</span>
                                <span class="vehicle-subtitle">${est.vehicleType}</span>
                            </div>
                        </div>
                        <div style="display: flex; align-items: center; gap: 10px;">
                            ${badgeHtml}
                            <img src="${iconSrc}" alt="${est.vehicleType}" class="card-vehicle-icon">
                        </div>
                    </div>

                    <div class="card-price-row">
                        <span class="price-number">₹${Math.round(est.totalFare)}</span>
                        <span class="eta-number">⏱️ ETA ~${est.estimatedTimeMin} mins</span>
                    </div>

                    <div class="card-breakdown-row">
                        <span>Base: ₹${Math.round(est.baseFare)}</span>
                        <span>${distanceRateText}</span>
                        <span>Surge: ${est.surgeMultiplier.toFixed(2)}x</span>
                    </div>
                </div>

                <div class="card-action-row">
                    <button type="button" class="btn-details-action">Fare Breakdown</button>
                    <a href="${bookUrl}" target="_blank" rel="noopener noreferrer" class="btn-book-action">Book on App ➔</a>
                </div>
            `;

            const detailsBtn = card.querySelector(".btn-details-action");
            detailsBtn.addEventListener("click", () => showBreakdownModal(est));

            fareCardsGrid.appendChild(card);
        });

        calculateSavings();
    }

    // ---------------- 6. Breakdown Modal ----------------
    function showBreakdownModal(est) {
        if (!est || !modalBreakdownContent || !modalProviderTitle || !breakdownModal) return;

        modalProviderTitle.textContent = `${est.providerName} - ${est.vehicleType} Tariff Calculation`;
        
        modalBreakdownContent.innerHTML = `
            <div style="display: flex; flex-direction: column; gap: 14px; font-size: 14px;">
                <div style="display: flex; justify-content: space-between; border-bottom: 1px solid var(--border-subtle); padding-bottom: 8px;">
                    <span style="color: var(--text-secondary);">Base Fare</span>
                    <strong style="color: var(--text-primary);">₹${est.baseFare.toFixed(2)}</strong>
                </div>
                <div style="display: flex; justify-content: space-between; border-bottom: 1px solid var(--border-subtle); padding-bottom: 8px;">
                    <span style="color: var(--text-secondary);">Distance Fare (${currentSearch ? currentSearch.distanceKm : 0} km)</span>
                    <strong style="color: var(--text-primary);">₹${est.distanceFare.toFixed(2)}</strong>
                </div>
                <div style="display: flex; justify-content: space-between; border-bottom: 1px solid var(--border-subtle); padding-bottom: 8px;">
                    <span style="color: var(--text-secondary);">Travel Duration Fare (~${est.estimatedTimeMin} mins)</span>
                    <strong style="color: var(--text-primary);">₹${est.timeFare.toFixed(2)}</strong>
                </div>
                <div style="display: flex; justify-content: space-between; border-bottom: 1px solid var(--border-subtle); padding-bottom: 8px;">
                    <span style="color: var(--text-secondary);">Peak Demand Surge Factor</span>
                    <strong style="color: ${est.surgeMultiplier > 1.0 ? 'var(--brand-accent)' : 'var(--text-primary)'};">${est.surgeMultiplier.toFixed(2)}x</strong>
                </div>
                <div style="display: flex; justify-content: space-between; padding-top: 8px; font-size: 18px; font-weight: 800; color: var(--text-primary);">
                    <span>Total Calculated Fare</span>
                    <span style="color: var(--brand-accent);">₹${est.totalFare.toFixed(2)}</span>
                </div>
                <p style="font-size: 12px; color: var(--text-muted); margin-top: 8px; line-height: 1.4;">
                    * Algorithmic calculation based on standard Indian city baseline tariffs. Toll taxes and state entry fees are not included.
                </p>
            </div>
        `;

        breakdownModal.classList.remove("hidden");
    }

    if (closeBreakdownBtn && breakdownModal) {
        closeBreakdownBtn.addEventListener("click", () => {
            breakdownModal.classList.add("hidden");
        });
    }

    // ---------------- 7. MySQL History ----------------
    async function loadSearchHistory() {
        if (!historyPageList) return;

        try {
            const response = await fetch("/api/history", {
                headers: getAuthHeaders()
            });

            if (response.status === 401) {
                redirectToLogin();
                return;
            }

            if (!response.ok) return;

            const searches = await response.json();
            allHistoryRecords = searches || [];
            renderHistoryPageList(allHistoryRecords);

        } catch (err) {
            console.error("[RideRadar] Could not load search history:", err);
        }
    }

    function renderHistoryPageList(searches) {
        if (!historyPageList) return;
        historyPageList.innerHTML = "";

        if (!searches || searches.length === 0) {
            historyPageList.innerHTML = `
                <div style="text-align: center; color: var(--text-muted); padding: 50px 20px; background: var(--bg-block); border: 1px solid var(--border-subtle); border-radius: var(--radius-md);">
                    <p style="font-size: 15px; margin-bottom: 12px;">No comparison searches recorded in MySQL yet.</p>
                    <a href="/compare" class="btn-primary" style="display: inline-block;">Compare Fares Now</a>
                </div>
            `;
            return;
        }

        searches.forEach(item => {
            const card = document.createElement("div");
            card.className = "history-record-card";
            const timeStr = item.searchTimestamp || "Recent Search";
            const historyIcon = getVehicleIconPath(item.vehicleType);

            card.innerHTML = `
                <div style="display: flex; align-items: center; gap: 14px;">
                    <img src="${historyIcon}" alt="${item.vehicleType || 'Ride'}" class="card-vehicle-icon" style="width: 32px; height: 32px;">
                    <div>
                        <div class="record-route-title">
                            <span>${item.pickupLocation}</span>
                            <span style="color: var(--brand-accent); margin: 0 6px;">➔</span>
                            <span>${item.dropLocation}</span>
                        </div>
                        <div class="record-metrics-row">
                            <span>🛣️ Road Distance: <strong>${item.distanceKm} km</strong></span>
                            <span>⏱️ Duration: <strong>~${item.estimatedDurationMin} mins</strong></span>
                            <span>🏷️ Tier: <strong>${item.vehicleType || 'ALL'}</strong></span>
                            <span>📅 Date: <strong>${timeStr}</strong></span>
                        </div>
                    </div>
                </div>
                <div>
                    <a href="/compare?pickup=${encodeURIComponent(item.pickupLocation)}&drop=${encodeURIComponent(item.dropLocation)}" class="btn-primary-sm">
                        <span>Search Again ➔</span>
                    </a>
                </div>
            `;

            historyPageList.appendChild(card);
        });
    }

    if (historySearchFilter) {
        historySearchFilter.addEventListener("input", (e) => {
            const query = e.target.value.toLowerCase().trim();
            if (!query) {
                renderHistoryPageList(allHistoryRecords);
                return;
            }

            const filtered = allHistoryRecords.filter(item => 
                (item.pickupLocation && item.pickupLocation.toLowerCase().includes(query)) ||
                (item.dropLocation && item.dropLocation.toLowerCase().includes(query)) ||
                (item.vehicleType && item.vehicleType.toLowerCase().includes(query))
            );
            renderHistoryPageList(filtered);
        });
    }

    if (refreshHistoryBtn) {
        refreshHistoryBtn.addEventListener("click", loadSearchHistory);
    }

    // ---------------- 8. Favourite Routes ----------------
    async function loadFavouriteRoutes() {
        if (!favouriteRoutesList) return;
        try {
            const response = await fetch("/api/favourites", { headers: getAuthHeaders() });
            if (response.status === 401) {
                redirectToLogin();
                return;
            }
            if (!response.ok) throw new Error("Could not load favourite routes.");
            renderFavouriteRoutes(await response.json());
        } catch (err) {
            favouriteRoutesList.textContent = err.message;
        }
    }

    function renderFavouriteRoutes(routes) {
        favouriteRoutesList.innerHTML = "";
        if (!routes || routes.length === 0) {
            favouriteRoutesList.textContent = "No favourite routes saved yet.";
            return;
        }

        routes.forEach(route => {
            const card = document.createElement("div");
            card.className = "history-record-card";

            const routeText = document.createElement("div");
            routeText.className = "record-route-title";
            routeText.textContent = `${route.source} -> ${route.destination}`;

            const details = document.createElement("div");
            details.className = "record-metrics-row";
            details.textContent = `Saved: ${route.createdAt || "Recent"}`;

            const content = document.createElement("div");
            content.append(routeText, details);

            const actions = document.createElement("div");
            const reuse = document.createElement("a");
            reuse.className = "btn-primary-sm";
            reuse.href = `/compare?pickup=${encodeURIComponent(route.source)}&drop=${encodeURIComponent(route.destination)}`;
            reuse.textContent = "Search Again";

            const remove = document.createElement("button");
            remove.type = "button";
            remove.className = "btn-secondary";
            remove.style.cssText = "margin-left: 8px; padding: 8px 12px; font-size: 12px;";
            remove.textContent = "Remove";
            remove.addEventListener("click", () => removeFavouriteRoute(route.favouriteId));

            actions.append(reuse, remove);
            card.append(content, actions);
            favouriteRoutesList.appendChild(card);
        });
    }

    async function removeFavouriteRoute(favouriteId) {
        try {
            const response = await fetch(`/api/favourites/${favouriteId}`, {
                method: "DELETE",
                headers: getAuthHeaders()
            });
            if (response.status === 401) {
                redirectToLogin();
                return;
            }
            if (!response.ok) throw new Error("Could not remove favourite route.");
            await loadFavouriteRoutes();
        } catch (err) {
            alert(err.message);
        }
    }

    if (saveFavouriteBtn) {
        saveFavouriteBtn.addEventListener("click", async () => {
            if (!currentSearch) return;
            try {
                const response = await fetch("/api/favourites", {
                    method: "POST",
                    headers: getAuthHeaders(),
                    body: JSON.stringify({
                        source: currentSearch.pickupLocation,
                        destination: currentSearch.dropLocation
                    })
                });
                const data = await response.json();
                if (response.status === 401) {
                    redirectToLogin();
                    return;
                }
                if (!response.ok) throw new Error(data.error || "Could not save favourite route.");
                saveFavouriteBtn.textContent = "Route Saved";
                saveFavouriteBtn.disabled = true;
            } catch (err) {
                alert(err.message);
            }
        });
    }

    // ---------------- 9. FAQ Accordion ----------------
    document.querySelectorAll(".faq-q").forEach(question => {
        question.addEventListener("click", () => {
            const card = question.closest(".faq-card");
            if (card) {
                card.classList.toggle("active");
            }
        });
    });

    // ---------------- Helpers ----------------
    function showLoading(isLoading) {
        if (!loadingSpinner) return;
        if (isLoading) {
            loadingSpinner.classList.remove("hidden");
            if (resultsSection) resultsSection.classList.add("hidden");
        } else {
            loadingSpinner.classList.add("hidden");
        }
    }
});
