"use strict";

const API_BASE = (() => {
  const configured = document.querySelector('meta[name="api-base-url"]')?.content.trim();
  if (configured) return configured.replace(/\/+$/, "");

  const { hostname, origin, protocol } = window.location;
  if (hostname === "localhost" || hostname === "127.0.0.1") {
    return `${protocol}//${hostname}:8080/api`;
  }
  return `${origin}/api`;
})();
const CART_STORAGE_KEY = "innovation_inventory_cart";
const COMPARE_STORAGE_KEY = "innovation_inventory_compare";
const DEMO_ORDERS_STORAGE_KEY = "innovation_inventory_demo_orders";
const CATEGORIES = [
  "Processors",
  "Memory",
  "Storage",
  "Motherboards",
  "Power",
  "Cooling",
  "Laptop Spares"
];

const PRODUCT_IMAGES = [
  { match: ["990 pro", "990pro"], file: "images/990 PRO 2TB NVMe SSD.jpg" },
  { match: ["7800x3d", "ryzen 7"], file: "images/Amd-Ryzen-7-7800X3D-Gaming-Processor.webp" },
  { match: ["14600k", "i5-14600k"], file: "images/Core i5-14600K Desktop Processor.jpg" },
  { match: ["crucial pro", "5600"], file: "images/Crucial Pro 32GB DDR5-5600 Kit.jpg" },
  { match: ["framework", "61wh", "battery"], file: "images/Framework Laptop 13 61Wh Replacement Battery.jpg" },
  { match: ["nf-a12x25", "noctua"], file: "images/NF-A12x25 PWM 120mm Premium Fan.jpg" },
  { match: ["peerless assassin", "120 se"], file: "images/Peerless Assassin 120 SE CPU Air Cooler.jpg" },
  { match: ["b760m", "pro b760m"], file: "images/PRO B760M-A WiFi DDR5 Motherboard.jpg" },
  { match: ["b650e", "rog strix"], file: "images/ROG Strix B650E-F Gaming WiFi Motherboard.jpg" },
  { match: ["sf850", "850w"], file: "images/SF850 850W SFX Fully Modular Power Supply.jpg" },
  { match: ["sn580", "wd blue"], file: "images/WD Blue SN580 1TB NVMe SSD.jpg" },
  { match: ["vengeance", "6000"], file: "images/Vengeance 64GB DDR5-6000 Kit.jpg" }
];

const FALLBACK_PRODUCTS = [
  { id: 1, sku: "CPU-AMD-7800X3D", name: "Ryzen 7 7800X3D Desktop Processor", brand: "AMD", category: "Processors", priceInr: 38990, priceUsd: 468, stockQty: 8, warrantyMonths: 36, compatibilityNote: "Requires Socket AM5 motherboard and DDR5 memory.", specs: { cores: 8, socket: "AM5", cacheMb: 104 } },
  { id: 2, sku: "CPU-INT-14600K", name: "Core i5-14600K Desktop Processor", brand: "Intel", category: "Processors", priceInr: 28990, priceUsd: 348, stockQty: 11, warrantyMonths: 36, compatibilityNote: "Compatible with Intel 600 and 700 series LGA1700 motherboards.", specs: { cores: 14, socket: "LGA1700", threads: 20 } },
  { id: 3, sku: "RAM-CRU-32G-5600", name: "Crucial Pro 32GB DDR5-5600 Kit", brand: "Crucial", category: "Memory", priceInr: 8490, priceUsd: 102, stockQty: 22, warrantyMonths: 120, compatibilityNote: "Supports Intel XMP 3.0 and AMD EXPO on DDR5 desktop boards.", specs: { type: "DDR5", speedMhz: 5600, capacityGb: 32 } },
  { id: 4, sku: "RAM-COR-64G-6000", name: "Vengeance 64GB DDR5-6000 Kit", brand: "Corsair", category: "Memory", priceInr: 16990, priceUsd: 204, stockQty: 0, warrantyMonths: 120, compatibilityNote: "Dual-channel 2x32GB DDR5 kit optimized for Intel XMP.", specs: { type: "DDR5", speedMhz: 6000, capacityGb: 64 } },
  { id: 5, sku: "SSD-SAM-990P-2T", name: "990 PRO 2TB NVMe SSD", brand: "Samsung", category: "Storage", priceInr: 17990, priceUsd: 216, stockQty: 14, warrantyMonths: 60, compatibilityNote: "Fits M.2 2280 slots; motherboard heatsink recommended.", specs: { interface: "PCIe 4.0 x4", capacityTb: 2, formFactor: "M.2 2280" } },
  { id: 6, sku: "SSD-WD-SN580-1T", name: "WD Blue SN580 1TB NVMe SSD", brand: "Western Digital", category: "Storage", priceInr: 6290, priceUsd: 76, stockQty: 25, warrantyMonths: 60, compatibilityNote: "M.2 2280 PCIe Gen 4.0 x4 DRAM-less NVMe SSD.", specs: { interface: "PCIe 4.0 x4", capacityTb: 1, formFactor: "M.2 2280" } },
  { id: 7, sku: "MB-ASU-B650EF", name: "ROG Strix B650E-F Gaming WiFi Motherboard", brand: "ASUS", category: "Motherboards", priceInr: 27990, priceUsd: 336, stockQty: 6, warrantyMonths: 36, compatibilityNote: "ATX AM5 motherboard with PCIe 5.0 x16 and Wi-Fi 6E.", specs: { socket: "AM5", chipset: "B650E", formFactor: "ATX" } },
  { id: 8, sku: "MB-MSI-B760MA", name: "PRO B760M-A WiFi DDR5 Motherboard", brand: "MSI", category: "Motherboards", priceInr: 15990, priceUsd: 192, stockQty: 7, warrantyMonths: 36, compatibilityNote: "Micro-ATX LGA1700 motherboard supporting 12th/13th/14th Gen Intel CPUs.", specs: { socket: "LGA1700", chipset: "B760", formFactor: "Micro-ATX" } },
  { id: 9, sku: "PSU-COR-SF850", name: "SF850 850W SFX Fully Modular Power Supply", brand: "Corsair", category: "Power", priceInr: 18490, priceUsd: 222, stockQty: 5, warrantyMonths: 84, compatibilityNote: "SFX form factor with ATX 3.1 and PCIe 5.1 12V-2x6 cable.", specs: { wattage: 850, efficiency: "80 PLUS Platinum", formFactor: "SFX" } },
  { id: 10, sku: "FAN-NOC-A12X25", name: "NF-A12x25 PWM 120mm Premium Fan", brand: "Noctua", category: "Cooling", priceInr: 2990, priceUsd: 36, stockQty: 19, warrantyMonths: 72, compatibilityNote: "Standard 120x25mm 4-pin PWM fan mount for cases and radiators.", specs: { sizeMm: 120, maxRpm: 2000, noiseDba: 22.6 } },
  { id: 11, sku: "CLR-TR-PA120SE", name: "Peerless Assassin 120 SE CPU Air Cooler", brand: "Thermalright", category: "Cooling", priceInr: 3890, priceUsd: 47, stockQty: 15, warrantyMonths: 36, compatibilityNote: "Includes mounting brackets for AM4, AM5, LGA1700, and LGA1200.", specs: { heightMm: 155, heatpipes: 6, fans: "Dual 120mm" } },
  { id: 12, sku: "BAT-FW-61WH", name: "Framework Laptop 13 61Wh Replacement Battery", brand: "Framework", category: "Laptop Spares", priceInr: 6990, priceUsd: 84, stockQty: 9, warrantyMonths: 24, compatibilityNote: "Compatible with all Framework Laptop 13 models (Intel & AMD).", specs: { voltageV: 15.4, chemistry: "Lithium-Ion", capacityWh: 61 } }
];

const elements = {
  productGrid: document.querySelector("#product-grid"),
  quickReviewPopover: document.querySelector("#quick-review-popover"),
  quickReviewLabel: document.querySelector("#quick-review-label"),
  quickReviewSpecs: document.querySelector("#quick-review-specs"),
  quickReviewCompatibility: document.querySelector("#quick-review-compatibility"),
  quickReviewWarranty: document.querySelector("#quick-review-warranty"),
  resultCount: document.querySelector("#result-count"),
  catalogMessage: document.querySelector("#catalog-message"),
  emptyState: document.querySelector("#empty-state"),
  categoryNav: document.querySelector("#category-nav"),
  brandSelect: document.querySelector("#brand-select"),
  inStockOnly: document.querySelector("#in-stock-only"),
  searchInput: document.querySelector("#search-input"),
  currencyToggle: document.querySelector("#currency-toggle"),
  currencyLabel: document.querySelector("#currency-label"),
  manifestTrigger: document.querySelector("#manifest-trigger"),
  cartCount: document.querySelector("#cart-count"),
  datasheetDialog: document.querySelector("#datasheet-dialog"),
  datasheetContent: document.querySelector("#datasheet-content"),
  datasheetClose: document.querySelector("#datasheet-close"),
  drawer: document.querySelector("#order-drawer"),
  drawerScrim: document.querySelector("#drawer-scrim"),
  drawerClose: document.querySelector("#drawer-close"),
  drawerItemCount: document.querySelector("#drawer-item-count"),
  cartItems: document.querySelector("#cart-items"),
  cartEmpty: document.querySelector("#cart-empty"),
  checkoutPanel: document.querySelector("#checkout-panel"),
  cartTotals: document.querySelector("#cart-totals"),
  checkoutForm: document.querySelector("#checkout-form"),
  checkoutError: document.querySelector("#checkout-error"),
  checkoutSubmit: document.querySelector("#checkout-submit"),
  receiptPanel: document.querySelector("#receipt-panel"),
  receiptSuccess: document.querySelector("#receipt-success"),
  receiptTitle: document.querySelector("#receipt-title"),
  receiptOrderCode: document.querySelector("#receipt-order-code"),
  receiptItems: document.querySelector("#receipt-items"),
  receiptTotals: document.querySelector("#receipt-totals"),
  copyOrderId: document.querySelector("#copy-order-id"),
  printReceipt: document.querySelector("#print-receipt"),
  printReceiptArea: document.querySelector("#print-receipt-area"),
  newOrder: document.querySelector("#new-order"),
  clearFilters: document.querySelector("#clear-filters"),
  compareTray: document.querySelector("#compare-tray"),
  compareCount: document.querySelector("#compare-count"),
  compareOpen: document.querySelector("#compare-open"),
  compareClear: document.querySelector("#compare-clear"),
  compareDialog: document.querySelector("#compare-dialog"),
  compareClose: document.querySelector("#compare-close"),
  compareContent: document.querySelector("#compare-content"),
  bomExport: document.querySelector("#bom-export"),
  bomImport: document.querySelector("#bom-import"),
  bomMessage: document.querySelector("#bom-message"),
  deliveryPincode: document.querySelector("#delivery-pincode"),
  pincodeCheck: document.querySelector("#pincode-check"),
  pincodeResult: document.querySelector("#pincode-result"),
  trackerForm: document.querySelector("#tracker-form"),
  trackerOrderId: document.querySelector("#tracker-order-id"),
  trackerResult: document.querySelector("#tracker-result"),
  receiptInvoice: document.querySelector("#receipt-invoice"),
  receiptTracker: document.querySelector("#receipt-tracker"),
  cancelOrderTemplate: document.querySelector("#cancel-order-template")
};

const state = {
  currency: "INR",
  category: "",
  brand: "",
  inStock: false,
  query: "",
  allProducts: [],
  visibleProducts: [],
  cart: loadCart(),
  compareSkus: loadCompare(),
  pincodeAvailability: null,
  activeReceipt: null,
  searchTimer: null,
  requestNumber: 0
};

const quickReview = {
  card: null,
  timer: null,
  frame: null,
  visible: false,
  pointerX: 0,
  pointerY: 0,
  x: 0,
  y: 0,
  targetX: 0,
  targetY: 0
};

function resolveProductImage(product) {
  if (product.imageUrl) return product.imageUrl;
  const haystack = `${product.name || ""} ${product.sku || ""}`.toLowerCase();
  const entry = PRODUCT_IMAGES.find((item) => item.match.some((key) => haystack.includes(key)));
  return entry ? encodeURI(entry.file) : "";
}

function loadCart() {
  try {
    const saved = JSON.parse(localStorage.getItem(CART_STORAGE_KEY) || "[]");
    if (!Array.isArray(saved)) {
      throw new TypeError("Saved order manifest must be an array.");
    }

    return saved
      .filter((item) => item && typeof item.sku === "string" && Number.isInteger(Number(item.quantity)))
      .map((item) => ({
        sku: item.sku,
        name: String(item.name || item.sku),
        image: String(item.image || resolveProductImage(item)),
        priceInr: Number(item.priceInr) || 0,
        priceUsd: Number(item.priceUsd) || 0,
        stockQty: Math.max(0, Number(item.stockQty) || 0),
        quantity: Math.max(1, Number(item.quantity) || 1)
      }))
      .filter((item) => item.stockQty > 0)
      .map((item) => ({ ...item, quantity: Math.min(item.quantity, item.stockQty) }));
  } catch (error) {
    console.error("Could not restore the saved order manifest.", error);
    window.addEventListener("DOMContentLoaded", () => {
      showCatalogMessage("Your saved manifest could not be read and has been cleared.");
    }, { once: true });
    return [];
  }
}

function loadCompare() {
  try {
    const saved = JSON.parse(localStorage.getItem(COMPARE_STORAGE_KEY) || "[]");
    return Array.isArray(saved)
      ? [...new Set(saved.filter((sku) => typeof sku === "string"))].slice(0, 3)
      : [];
  } catch (error) {
    console.error("Could not restore the comparison selection.", error);
    return [];
  }
}

function saveCart() {
  try {
    localStorage.setItem(CART_STORAGE_KEY, JSON.stringify(state.cart));
  } catch (error) {
    console.error("Could not save the order manifest.", error);
    showCheckoutError("Your browser could not save this manifest. Check available local storage and try again.");
  }
}

function escapeHtml(value) {
  return String(value)
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;")
    .replaceAll("'", "&#39;");
}

function formatSpecValue(value) {
  if (Array.isArray(value)) {
    return value.map(formatSpecValue).join(", ");
  }
  if (value && typeof value === "object") {
    return Object.entries(value).map(([key, child]) => `${key}: ${formatSpecValue(child)}`).join(", ");
  }
  if (typeof value === "boolean") {
    return value ? "Yes" : "No";
  }
  return String(value);
}

function formatSpecLabel(value) {
  return String(value)
    .replaceAll(/([a-z0-9])([A-Z])/g, "$1 $2")
    .replaceAll(/[_-]+/g, " ")
    .replace(/^./, (letter) => letter.toUpperCase());
}

function formatMoney(value, currency = state.currency) {
  const amount = Number(value) || 0;
  return new Intl.NumberFormat("en-IN", {
    style: "currency",
    currency,
    minimumFractionDigits: 2,
    maximumFractionDigits: 2
  }).format(amount);
}

function toCents(value) {
  return Math.round((Number(value) + Number.EPSILON) * 100);
}

function fromCents(value) {
  return value / 100;
}

function calculateTotals(items, currency = state.currency) {
  const priceKey = currency === "INR" ? "priceInr" : "priceUsd";
  const grossSubtotalCents = items.reduce((total, item) => {
    return total + toCents(item[priceKey]) * item.quantity;
  }, 0);
  const discountCents = items.reduce((total, item) => {
    return total + percentageCents(toCents(item[priceKey]) * item.quantity, bulkDiscountPercent(item.quantity));
  }, 0);
  const subtotalCents = grossSubtotalCents - discountCents;
  const gstCents = Math.floor((subtotalCents * 18 + 50) / 100);
  const freeShippingThreshold = currency === "INR" ? 500000 : 6000;
  const shippingCents = subtotalCents >= freeShippingThreshold
    ? 0
    : currency === "INR" ? 19900 : 1200;

  return {
    subtotal: fromCents(subtotalCents),
    grossSubtotal: fromCents(grossSubtotalCents),
    discountAmount: fromCents(discountCents),
    gstAmount: fromCents(gstCents),
    shippingFee: fromCents(shippingCents),
    grandTotal: fromCents(subtotalCents + gstCents + shippingCents)
  };
}

function percentageCents(cents, percent) {
  return Math.floor((cents * percent + 50) / 100);
}

function bulkDiscountPercent(quantity) {
  return quantity >= 10 ? 15 : quantity >= 5 ? 8 : 0;
}

function productPrice(product, currency = state.currency) {
  return currency === "INR" ? product.priceInr : product.priceUsd;
}

function categoryArt(category, large = false) {
  const art = {
    Processors: `
      <rect x="34" y="34" width="60" height="60" rx="4"/>
      <rect x="43" y="43" width="42" height="42" rx="2"/>
      <path d="M50 50h28v28H50zM50 12v22m14-22v22m14-22v22M50 94v22m14-22v22m14-22v22M12 50h22m-22 14h22m-22 14h22m60-28h22m-22 14h22m-22 14h22"/>
      <path d="M55 56h18v18H55z"/>
    `,
    Memory: `
      <rect x="22" y="40" width="84" height="42" rx="3"/>
      <path d="M33 48h14v18H33zm21 0h14v18H54zm21 0h14v18H75zm21 0h5v18h-5zM30 82v12m12-12v12m12-12v12m12-12v12m12-12v12m12-12v12m12-12v12"/>
      <path d="M18 94h92"/>
    `,
    Storage: `
      <rect x="27" y="24" width="74" height="80" rx="5"/>
      <circle cx="64" cy="58" r="20"/>
      <circle cx="64" cy="58" r="6"/>
      <path d="M64 38v14m0 12v14m-20-20h14m12 0h14M43 88h42m-42 7h30"/>
    `,
    Motherboards: `
      <path d="M38 20h42l18 18v58H38z"/>
      <rect x="48" y="30" width="24" height="24" rx="2"/>
      <rect x="52" y="65" width="20" height="18" rx="2"/>
      <path d="M80 44h10m-10 7h10m-10 7h10m-10 7h10M45 60h4m-4 6h4m-4 6h4m42 19h8M56 20V12m12 8V12m12 84v8m-24-8v8"/>
    `,
    Power: `
      <rect x="25" y="34" width="78" height="58" rx="4"/>
      <circle cx="83" cy="63" r="16"/>
      <circle cx="83" cy="63" r="4"/>
      <path d="M83 47v12m14 4H85m-2 16V67m-14-4h12M35 46h24m-24 9h24m-24 9h9m-9 9h9M48 92v13m14-13v13m14-13v13"/>
    `,
    Cooling: `
      <circle cx="64" cy="64" r="39"/>
      <circle cx="64" cy="64" r="7"/>
      <path d="M64 57c-10-22-3-31 6-29 11 2 7 19-2 32m3 7c23-7 31 1 26 10-6 10-21 1-30-6m-6 0c-13 20-25 18-27 9-3-11 14-17 31-15m-4-7C40 47 39 35 48 32c10-4 18 13 14 32m9 6c5 24-3 32-12 27-10-6-2-22 8-31"/>
      <path d="M64 14v11m50 39h-11M64 114v-11M14 64h11"/>
    `,
    "Laptop Spares": `
      <rect x="30" y="28" width="68" height="51" rx="3"/>
      <path d="M22 88h84l-7 9H29z"/>
      <rect x="39" y="36" width="50" height="36"/>
      <path d="M54 52h20m-10-10v20m-8 8h16"/>
      <circle cx="64" cy="83" r="1"/>
    `
  };
  const viewBox = large ? "0 0 128 128" : "0 0 128 128";
  const paths = art[category] || `
    <rect x="31" y="31" width="66" height="66" rx="3"/>
    <path d="M44 47h40v34H44zm-9 58h58M54 31v-9m20 9v-9"/>
    <circle cx="64" cy="64" r="8"/>
  `;

  return `<svg viewBox="${viewBox}" fill="none" stroke="currentColor" stroke-width="1.25" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">${paths}</svg>`;
}

function renderProductMedia(product, large = false) {
  const imageSrc = resolveProductImage(product);
  const fallbackSvg = categoryArt(product.category, large);
  if (!imageSrc) return fallbackSvg;

  return `<img src="${escapeHtml(imageSrc)}" alt="${escapeHtml(product.name)}" ${large ? "" : 'loading="lazy"'}><template class="art-fallback">${fallbackSvg}</template>`;
}

function attachMediaFallback(container) {
  const img = container.querySelector("img");
  const fallback = container.querySelector("template.art-fallback");
  if (!img || !fallback) return;

  img.addEventListener("error", () => {
    img.replaceWith(fallback.content.cloneNode(true));
  }, { once: true });
}

function showCatalogMessage(message, status = "warning") {
  elements.catalogMessage.textContent = message;
  elements.catalogMessage.className = `status-banner is-${status}`;
  elements.catalogMessage.hidden = false;
}

function clearCatalogMessage() {
  elements.catalogMessage.textContent = "";
  elements.catalogMessage.className = "status-banner";
  elements.catalogMessage.hidden = true;
}

function showCheckoutError(message) {
  elements.checkoutError.textContent = message;
  elements.checkoutError.hidden = false;
}

function clearCheckoutError() {
  elements.checkoutError.textContent = "";
  elements.checkoutError.hidden = true;
}

async function fetchProducts({ refreshBrands = false } = {}) {
  const requestId = ++state.requestNumber;
  const params = new URLSearchParams();
  if (state.category) params.set("category", state.category);
  if (state.brand) params.set("brand", state.brand);
  if (state.inStock) params.set("inStock", "true");
  if (state.query.trim()) params.set("q", state.query.trim());

  elements.productGrid.setAttribute("aria-busy", "true");
  clearCatalogMessage();

  try {
    const response = await fetch(`${API_BASE}/products${params.size ? `?${params}` : ""}`);
    if (!response.ok) {
      throw new Error(`Inventory request failed (${response.status}).`);
    }

    const products = await response.json();
    if (!Array.isArray(products)) {
      throw new TypeError("The inventory API returned an unexpected response.");
    }
    if (requestId !== state.requestNumber) return;

    state.visibleProducts = products;
    showCatalogMessage("Live inventory connected.", "connected");
    if (refreshBrands || state.allProducts.length === 0) {
      state.allProducts = products;
    }
    populateBrands();
    renderProducts();
  } catch (error) {
    if (requestId !== state.requestNumber) return;
    console.warn("API offline, loading local inventory catalog.", error);
    showCatalogMessage(
      "Backend unreachable — showing demo inventory. Online checkout and live stock updates are unavailable.",
      "offline"
    );
    const q = state.query.trim().toLowerCase();
    state.allProducts = FALLBACK_PRODUCTS;
    state.visibleProducts = FALLBACK_PRODUCTS.filter((p) => {
      if (state.category && p.category !== state.category) return false;
      if (state.brand && p.brand !== state.brand) return false;
      if (state.inStock && p.stockQty < 1) return false;
      if (q && !`${p.name} ${p.brand} ${p.sku}`.toLowerCase().includes(q)) return false;
      return true;
    });
    populateBrands();
    renderProducts();
  } finally {
    if (requestId === state.requestNumber) {
      elements.productGrid.setAttribute("aria-busy", "false");
    }
  }
}

function populateBrands() {
  const currentValue = state.brand;
  const brands = [...new Set(state.allProducts.map((product) => product.brand).filter(Boolean))]
    .sort((first, second) => first.localeCompare(second));
  elements.brandSelect.replaceChildren(new Option("All brands", ""));
  for (const brand of brands) {
    elements.brandSelect.add(new Option(brand, brand));
  }
  elements.brandSelect.value = brands.includes(currentValue) ? currentValue : "";
  state.brand = elements.brandSelect.value;
}

function renderProducts() {
  hideQuickReview();
  elements.productGrid.replaceChildren();
  elements.resultCount.textContent = `(${state.visibleProducts.length.toString().padStart(2, "0")})`;
  elements.emptyState.hidden = state.visibleProducts.length > 0;

  state.visibleProducts.forEach((product, index) => {
    elements.productGrid.append(createProductCard(product, index));
  });
}

function createProductCard(product, index) {
  const card = document.createElement("article");
  card.className = "product-card";
  card.tabIndex = 0;
  card.setAttribute("role", "group");
  card.setAttribute("aria-label", `View datasheet for ${product.name}`);
  card.style.setProperty("--reveal-delay", `${Math.min(index * 35, 320)}ms`);

  const specEntries = Object.entries(product.specs || {}).slice(0, 3);
  const specMarkup = specEntries.map(([key, value]) => {
    return `<span class="spec-chip">${escapeHtml(formatSpecLabel(key))}: ${escapeHtml(formatSpecValue(value))}</span>`;
  }).join("");
  const stockQty = Math.max(0, Number(product.stockQty) || 0);
  const inStock = stockQty > 0;

  card.innerHTML = `
    <div class="card-art">${renderProductMedia(product)}<span class="art-caption">FIG. ${String(product.id).padStart(2, "0")}</span></div>
    <div class="card-meta"><span class="card-category">${escapeHtml(product.category)}</span><span class="card-sku">${escapeHtml(product.sku)}</span></div>
    <h3>${escapeHtml(product.name)}</h3>
    <div class="spec-preview">${specMarkup}</div>
    <div class="card-compare"><button class="compare-toggle${state.compareSkus.includes(product.sku) ? " is-selected" : ""}" type="button" aria-pressed="${state.compareSkus.includes(product.sku)}">${state.compareSkus.includes(product.sku) ? "Selected" : "Compare"}</button></div>
    <div class="card-bottom">
      <span class="stock-label ${inStock ? "" : "is-out"}">${inStock ? `${stockQty} in stock` : "Out of Stock"}</span>
      <div class="card-price-row">
        <span class="card-price">${formatMoney(productPrice(product))}</span>
        <button class="add-button" type="button" aria-label="Add ${escapeHtml(product.name)} to order" ${inStock ? "" : "disabled"}>+</button>
      </div>
    </div>`;

  attachMediaFallback(card.querySelector(".card-art"));

  card.addEventListener("click", (event) => {
    if (event.target.closest(".add-button, .compare-toggle")) return;
    openDatasheet(product.sku);
  });
  card.addEventListener("keydown", (event) => {
    if (event.target !== card || !["Enter", " "].includes(event.key)) return;
    event.preventDefault();
    openDatasheet(product.sku);
  });
  card.querySelector(".add-button").addEventListener("click", (event) => {
    event.stopPropagation();
    addToCart(product);
  });
  card.querySelector(".compare-toggle").addEventListener("click", (event) => {
    event.stopPropagation();
    toggleCompare(product.sku);
  });
  bindQuickReview(card, product);
  return card;
}

function toggleCompare(sku) {
  if (state.compareSkus.includes(sku)) {
    state.compareSkus = state.compareSkus.filter((item) => item !== sku);
  } else if (state.compareSkus.length < 3) {
    state.compareSkus.push(sku);
  } else {
    showCatalogMessage("You can compare up to 3 products at a time.");
    return;
  }

  try {
    localStorage.setItem(COMPARE_STORAGE_KEY, JSON.stringify(state.compareSkus));
  } catch (error) {
    console.error("Could not save the comparison selection.", error);
    showCatalogMessage("Your browser could not save the comparison selection.");
  }
  updateCompareTray();
  renderProducts();
}

function updateCompareTray() {
  const count = state.compareSkus.length;
  elements.compareTray.hidden = count === 0;
  elements.compareCount.textContent = `${count} ${count === 1 ? "product" : "products"} selected`;
  elements.compareOpen.disabled = count < 2;
}

async function openComparison() {
  if (state.compareSkus.length < 2) return;
  elements.compareContent.innerHTML = '<div class="dialog-loading" role="status">Loading live product specifications…</div>';
  elements.compareDialog.showModal();
  try {
    const response = await fetch(`${API_BASE}/products/batch?skus=${encodeURIComponent(state.compareSkus.join(","))}`);
    if (!response.ok) throw new Error(`Comparison lookup failed (${response.status}).`);
    const products = await response.json();
    renderComparison(products);
  } catch (error) {
    console.warn("Live comparison unavailable; using the local catalog.", error);
    const catalog = [...state.allProducts, ...FALLBACK_PRODUCTS];
    renderComparison(state.compareSkus
      .map((sku) => catalog.find((product) => product.sku === sku))
      .filter(Boolean));
  }
}

function renderComparison(products) {
  if (products.length < 2) {
    elements.compareContent.innerHTML = '<p class="datasheet-error" role="alert">At least two selected products could not be found.</p>';
    return;
  }

  const specKeys = [...new Set(products.flatMap((product) => Object.keys(product.specs || {})))];
  const headings = products.map((product) => `<th scope="col">${escapeHtml(product.name)}<span>${escapeHtml(product.sku)}</span></th>`).join("");
  const rows = [
    ["Price", (product) => formatMoney(productPrice(product))],
    ["Stock", (product) => `${Math.max(0, Number(product.stockQty) || 0)} available`],
    ...specKeys.map((key) => [formatSpecLabel(key), (product) => (
      Object.hasOwn(product.specs || {}, key) ? formatSpecValue(product.specs[key]) : "—"
    )])
  ];
  elements.compareContent.innerHTML = `
    <div class="compare-table-wrap"><table class="compare-table">
      <thead><tr><th scope="col">Specification</th>${headings}</tr></thead>
      <tbody>${rows.map(([label, valueFor]) => `<tr><th scope="row">${escapeHtml(label)}</th>${products.map((product) => `<td>${escapeHtml(valueFor(product))}</td>`).join("")}</tr>`).join("")}</tbody>
    </table></div>`;
}

function bindQuickReview(card, product) {
  if (!window.matchMedia("(hover: hover)").matches) return;

  card.addEventListener("mouseenter", (event) => {
    hideQuickReview();
    quickReview.card = card;
    quickReview.pointerX = event.clientX;
    quickReview.pointerY = event.clientY;
    renderQuickReview(product);
    quickReview.timer = window.setTimeout(() => {
      if (quickReview.card !== card) return;
      showQuickReview();
    }, 160);
  });

  card.addEventListener("mousemove", (event) => {
    if (quickReview.card !== card) return;
    quickReview.pointerX = event.clientX;
    quickReview.pointerY = event.clientY;
    if (quickReview.visible) scheduleQuickReviewFrame();
  });

  card.addEventListener("mouseleave", () => {
    if (quickReview.card === card) hideQuickReview();
  });
}

function renderQuickReview(product) {
  elements.quickReviewLabel.textContent = `QUICK REVIEW · ${product.sku}`;
  elements.quickReviewCompatibility.textContent = product.compatibilityNote || "Compatibility details not listed.";
  elements.quickReviewWarranty.textContent = `${Number(product.warrantyMonths) || 0} months limited warranty`;
  elements.quickReviewSpecs.replaceChildren();

  const specs = Object.entries(product.specs || {});
  if (specs.length === 0) {
    const emptyRow = document.createElement("div");
    emptyRow.className = "quick-review-spec-row";
    emptyRow.textContent = "No specifications listed.";
    elements.quickReviewSpecs.append(emptyRow);
    return;
  }

  for (const [key, value] of specs) {
    const row = document.createElement("div");
    const label = document.createElement("span");
    const detail = document.createElement("span");
    row.className = "quick-review-spec-row";
    label.textContent = formatSpecLabel(key);
    detail.textContent = formatSpecValue(value);
    row.append(label, detail);
    elements.quickReviewSpecs.append(row);
  }
}

function showQuickReview() {
  const popover = elements.quickReviewPopover;
  const target = calculateQuickReviewTarget();
  quickReview.x = target.x;
  quickReview.y = target.y;
  quickReview.targetX = target.x;
  quickReview.targetY = target.y;
  popover.style.left = `${quickReview.x}px`;
  popover.style.top = `${quickReview.y}px`;
  popover.setAttribute("aria-hidden", "false");
  quickReview.visible = true;
  window.requestAnimationFrame(() => {
    if (quickReview.visible) popover.classList.add("is-visible");
  });
}

function calculateQuickReviewTarget() {
  const margin = 12;
  const gap = 18;
  const popover = elements.quickReviewPopover;
  const width = popover.offsetWidth;
  const height = popover.offsetHeight;
  let x = quickReview.pointerX + gap;
  let y = quickReview.pointerY + gap;

  if (x + width > window.innerWidth - margin) {
    x = quickReview.pointerX - width - gap;
  }
  if (y + height > window.innerHeight - margin) {
    y = quickReview.pointerY - height - gap;
  }

  return {
    x: Math.max(margin, Math.min(x, window.innerWidth - width - margin)),
    y: Math.max(margin, Math.min(y, window.innerHeight - height - margin))
  };
}

function scheduleQuickReviewFrame() {
  if (quickReview.frame !== null || !quickReview.visible) return;

  quickReview.frame = window.requestAnimationFrame(() => {
    quickReview.frame = null;
    if (!quickReview.visible) return;

    const target = calculateQuickReviewTarget();
    quickReview.targetX = target.x;
    quickReview.targetY = target.y;
    quickReview.x += (quickReview.targetX - quickReview.x) * 0.22;
    quickReview.y += (quickReview.targetY - quickReview.y) * 0.22;

    if (Math.abs(quickReview.targetX - quickReview.x) < 0.5) quickReview.x = quickReview.targetX;
    if (Math.abs(quickReview.targetY - quickReview.y) < 0.5) quickReview.y = quickReview.targetY;

    elements.quickReviewPopover.style.left = `${quickReview.x}px`;
    elements.quickReviewPopover.style.top = `${quickReview.y}px`;

    if (quickReview.x !== quickReview.targetX || quickReview.y !== quickReview.targetY) {
      scheduleQuickReviewFrame();
    }
  });
}

function hideQuickReview() {
  window.clearTimeout(quickReview.timer);
  quickReview.timer = null;
  quickReview.card = null;
  quickReview.visible = false;
  elements.quickReviewPopover.classList.remove("is-visible");
  elements.quickReviewPopover.setAttribute("aria-hidden", "true");
  if (quickReview.frame !== null) {
    window.cancelAnimationFrame(quickReview.frame);
    quickReview.frame = null;
  }
}

async function openDatasheet(sku) {
  hideQuickReview();
  elements.datasheetContent.innerHTML = '<div class="dialog-loading" role="status">Loading component data…</div>';
  if (!elements.datasheetDialog.open) {
    elements.datasheetDialog.showModal();
  }

  try {
    const response = await fetch(`${API_BASE}/products/${encodeURIComponent(sku)}`);
    const product = await response.json();
    if (!response.ok) {
      throw new Error(product.message || `Could not load this datasheet (${response.status}).`);
    }
    renderDatasheet(product);
  } catch (error) {
    const fallback = FALLBACK_PRODUCTS.find((item) => item.sku === sku);
    if (fallback) {
      renderDatasheet(fallback);
      return;
    }
    console.error("Could not load component datasheet.", error);
    elements.datasheetContent.innerHTML = `<p class="datasheet-error" role="alert">${escapeHtml(error.message || "Could not load this datasheet.")}</p>`;
  }
}

function renderDatasheet(product) {
  const specs = Object.entries(product.specs || {});
  const specsMarkup = specs.length
    ? specs.map(([key, value]) => `<tr><th scope="row">${escapeHtml(formatSpecLabel(key))}</th><td>${escapeHtml(formatSpecValue(value))}</td></tr>`).join("")
    : '<tr><th scope="row">Specifications</th><td>No specifications listed.</td></tr>';
  const stockQty = Math.max(0, Number(product.stockQty) || 0);

  elements.datasheetContent.innerHTML = `
    <div class="datasheet-hero">
      <div class="datasheet-art">${renderProductMedia(product, true)}</div>
      <div class="datasheet-heading">
        <div class="card-meta"><span>${escapeHtml(product.category)}</span><span>${escapeHtml(product.sku)}</span></div>
        <h2 id="datasheet-title">${escapeHtml(product.name)}</h2>
        <span class="stock-label ${stockQty > 0 ? "" : "is-out"}">${stockQty > 0 ? `${stockQty} in stock` : "Out of Stock"}</span>
        <p class="datasheet-price">${formatMoney(productPrice(product))}</p>
        <button class="button button-dark datasheet-add" type="button" ${stockQty > 0 ? "" : "disabled"}>
          <span>Add to Order</span><span aria-hidden="true">＋</span>
        </button>
      </div>
    </div>
    <section class="datasheet-section">
      <h3>Technical specifications</h3>
      <table class="spec-table"><tbody>${specsMarkup}</tbody></table>
    </section>
    <section class="datasheet-section">
      <h3>Warranty</h3>
      <p class="compatibility-note">${Number(product.warrantyMonths) || 0} months limited warranty.</p>
    </section>
    <section class="datasheet-section">
      <h3>Compatibility note</h3>
      <p class="compatibility-note">${escapeHtml(product.compatibilityNote || "Refer to the manufacturer for compatibility details.")}</p>
    </section>`;

  attachMediaFallback(elements.datasheetContent.querySelector(".datasheet-art"));

  elements.datasheetContent.querySelector(".datasheet-add").addEventListener("click", () => {
    addToCart(product);
  });
}

function addToCart(product) {
  const stockQty = Math.max(0, Number(product.stockQty) || 0);
  if (stockQty < 1) return;

  const existing = state.cart.find((item) => item.sku === product.sku);
  const image = resolveProductImage(product);
  if (existing) {
    existing.stockQty = stockQty;
    existing.quantity = Math.min(stockQty, existing.quantity + 1);
    existing.name = product.name;
    existing.image = image || existing.image;
    existing.priceInr = Number(product.priceInr) || 0;
    existing.priceUsd = Number(product.priceUsd) || 0;
  } else {
    state.cart.push({
      sku: product.sku,
      name: product.name,
      image,
      priceInr: Number(product.priceInr) || 0,
      priceUsd: Number(product.priceUsd) || 0,
      stockQty,
      quantity: 1
    });
  }

  saveCart();
  renderCart();
}

function updateCartQuantity(sku, delta) {
  const item = state.cart.find((entry) => entry.sku === sku);
  if (!item) return;
  item.quantity = Math.min(item.stockQty, Math.max(1, item.quantity + delta));
  saveCart();
  renderCart();
}

function removeFromCart(sku) {
  state.cart = state.cart.filter((item) => item.sku !== sku);
  saveCart();
  renderCart();
}

function renderCart() {
  const totalQuantity = state.cart.reduce((total, item) => total + item.quantity, 0);
  elements.cartCount.textContent = String(totalQuantity);
  elements.cartCount.setAttribute("aria-label", `${totalQuantity} ${totalQuantity === 1 ? "item" : "items"}`);
  elements.drawerItemCount.textContent = String(totalQuantity).padStart(2, "0");
  elements.cartEmpty.hidden = state.cart.length > 0;
  elements.checkoutPanel.hidden = state.cart.length === 0;
  elements.cartItems.replaceChildren();

  for (const item of state.cart) {
    const thumbSrc = item.image || resolveProductImage(item);
    const discountPercent = bulkDiscountPercent(item.quantity);
    const discountAmount = fromCents(percentageCents(
      toCents(productPrice(item)) * item.quantity,
      discountPercent
    ));
    const line = document.createElement("article");
    line.className = `cart-line${thumbSrc ? " has-thumb" : ""}`;
    line.innerHTML = `
      ${thumbSrc ? `<img class="cart-line-thumb" src="${escapeHtml(thumbSrc)}" alt="">` : ""}
      <div class="cart-line-info">
        <p class="eyebrow">${escapeHtml(item.sku)}</p>
        <h3>${escapeHtml(item.name)}</h3>
        <span class="cart-line-price">${formatMoney(productPrice(item))} each</span>
        ${discountPercent ? `<span class="bulk-savings">${discountPercent}% bulk discount · save ${formatMoney(discountAmount)}</span>` : ""}
      </div>
      <div class="cart-line-actions">
        <div class="quantity-control" aria-label="Quantity">
          <button type="button" data-quantity="-1" aria-label="Decrease quantity" ${item.quantity <= 1 ? "disabled" : ""}>−</button>
          <span>${item.quantity}</span>
          <button type="button" data-quantity="1" aria-label="Increase quantity" ${item.quantity >= item.stockQty ? "disabled" : ""}>+</button>
        </div>
        <button class="remove-item" type="button" aria-label="Remove ${escapeHtml(item.name)}">×</button>
      </div>`;
    const thumb = line.querySelector(".cart-line-thumb");
    if (thumb) {
      thumb.addEventListener("error", () => {
        thumb.remove();
        line.classList.remove("has-thumb");
      }, { once: true });
    }
    line.querySelectorAll("[data-quantity]").forEach((button) => {
      button.addEventListener("click", () => updateCartQuantity(item.sku, Number(button.dataset.quantity)));
    });
    line.querySelector(".remove-item").addEventListener("click", () => removeFromCart(item.sku));
    elements.cartItems.append(line);
  }

  renderTotals(elements.cartTotals, calculateTotals(state.cart));
  clearCheckoutError();
}

function renderTotals(container, totals, { compact = false, currency = state.currency } = {}) {
  const discountAmount = Number(totals.discountAmount) || 0;
  const grossSubtotal = Number.isFinite(Number(totals.grossSubtotal))
    ? Number(totals.grossSubtotal)
    : Number(totals.subtotal) + discountAmount;
  const subtotalLabel = discountAmount > 0 ? "Taxable subtotal" : "Subtotal";
  container.innerHTML = `
    <div class="total-row"><span>Subtotal</span><span>${formatMoney(grossSubtotal, currency)}</span></div>
    ${discountAmount > 0 ? `<div class="total-row total-discount"><span>Bulk discount</span><span>−${formatMoney(discountAmount, currency)}</span></div>` : ""}
    ${discountAmount > 0 ? `<div class="total-row"><span>${subtotalLabel}</span><span>${formatMoney(totals.subtotal, currency)}</span></div>` : ""}
    <div class="total-row"><span>GST · 18%</span><span>${formatMoney(totals.gstAmount, currency)}</span></div>
    <div class="total-row"><span>Shipping</span><span>${formatMoney(totals.shippingFee, currency)}</span></div>
    <div class="total-row total-grand"><span>${compact ? "Total paid" : "Grand total"}</span><span>${formatMoney(totals.grandTotal, currency)}</span></div>`;
}

function openDrawer() {
  hideQuickReview();
  elements.drawer.classList.add("is-open");
  elements.drawer.setAttribute("aria-hidden", "false");
  elements.drawerScrim.hidden = false;
  elements.manifestTrigger.setAttribute("aria-expanded", "true");
  document.body.classList.add("drawer-open");
  elements.drawerClose.focus();
}

function closeDrawer() {
  elements.drawer.classList.remove("is-open");
  elements.drawer.setAttribute("aria-hidden", "true");
  elements.drawerScrim.hidden = true;
  elements.manifestTrigger.setAttribute("aria-expanded", "false");
  document.body.classList.remove("drawer-open");
  elements.manifestTrigger.focus();
}

function showReceipt(receipt) {
  state.activeReceipt = receipt;
  const cancelled = receipt.fulfillmentStatus === "CANCELLED";
  elements.checkoutPanel.hidden = true;
  elements.cartEmpty.hidden = true;
  elements.cartItems.replaceChildren();
  elements.receiptPanel.hidden = false;
  elements.receiptSuccess.classList.toggle("is-cancelled", cancelled);
  const icon = cancelled ? "×" : receipt.demo ? "!" : "✓";
  const label = receipt.demo
    ? cancelled ? "DEMO · CANCELLED LOCALLY" : "DEMO · NOT SUBMITTED"
    : cancelled ? "ORDER CANCELLED" : "ORDER CONFIRMED";
  elements.receiptSuccess.innerHTML = `<span aria-hidden="true">${icon}</span> ${label}`;
  elements.receiptTitle.innerHTML = cancelled ? "Order<br><em>cancelled.</em>" : "Your parts are<br><em>in motion.</em>";
  elements.receiptOrderCode.textContent = receipt.orderCode;

  elements.receiptItems.innerHTML = (receipt.items || []).map((item) => `
    <div class="receipt-item">
      <div><strong>${escapeHtml(item.name)}</strong><span>${escapeHtml(item.sku)} · ${item.quantity} × ${formatMoney(item.unitPrice, receipt.currency)}</span>
      ${item.bulkDiscountPercent ? `<span class="bulk-savings">${item.bulkDiscountPercent}% bulk discount · saved ${formatMoney(item.discountAmount, receipt.currency)}</span>` : ""}</div>
      <b>${formatMoney(item.lineTotal, receipt.currency)}</b>
    </div>`).join("");
  renderTotals(elements.receiptTotals, {
    subtotal: receipt.subtotal,
    discountAmount: receipt.discountAmount || 0,
    gstAmount: receipt.gstAmount,
    shippingFee: receipt.shippingFee,
    grandTotal: receipt.grandTotal
  }, { compact: true, currency: receipt.currency });
  elements.receiptInvoice.innerHTML = renderInvoice(receipt);
  renderTimeline(
    elements.receiptTracker,
    receipt.fulfillmentStatus || "PACKED",
    receipt.statusNote || "Your order is packed and being prepared for dispatch.",
    [`${(receipt.items || []).length} line items`, formatMoney(receipt.grandTotal, receipt.currency)],
    receipt.refundMessage
  );
  renderCancelControl(elements.receiptTracker, receipt);
  const gstInvoice = receipt.buyerGstin ? `
    <div class="print-invoice">
      <h2>B2B Tax Invoice</h2>
      <p>Buyer GSTIN: ${escapeHtml(receipt.buyerGstin)} · ${isValidGstin(receipt.buyerGstin) ? "Valid format" : "Invalid format"}</p>
      <p>Taxable value: ${formatMoney(receipt.subtotal, receipt.currency)}</p>
      ${receipt.taxSplitType === "CGST_SGST"
        ? `<p>CGST: ${formatMoney(fromCents(receipt.cgstCents || 0), receipt.currency)} · SGST: ${formatMoney(fromCents(receipt.sgstCents || 0), receipt.currency)}</p>`
        : `<p>IGST: ${formatMoney(fromCents(receipt.igstCents || 0), receipt.currency)}</p>`}
    </div>` : "";
  elements.printReceiptArea.innerHTML = `
    <p class="print-kicker">INNOVATION INVENTORY · ORDER RECEIPT</p>
    <h1>${cancelled ? "Order cancelled" : receipt.demo ? "Demo order · not submitted" : "Order confirmed"}</h1>
    <p class="print-order-code">${escapeHtml(receipt.orderCode)}</p>
    <p>${escapeHtml(receipt.customerName)} · ${escapeHtml(receipt.customerEmail)}</p>
    <p>${escapeHtml(receipt.shippingAddress)}</p>
    ${receipt.refundMessage ? `<p>${escapeHtml(receipt.refundMessage)}</p>` : ""}
    ${(receipt.items || []).map((item) => `
      <div class="print-line"><span>${escapeHtml(item.name)} · ${item.quantity} × ${formatMoney(item.unitPrice, receipt.currency)}${item.bulkDiscountPercent ? ` · ${item.bulkDiscountPercent}% bulk savings ${formatMoney(item.discountAmount, receipt.currency)}` : ""}</span><strong>${formatMoney(item.lineTotal, receipt.currency)}</strong></div>`).join("")}
    <div class="print-line"><span>Subtotal</span><span>${formatMoney(Number(receipt.subtotal) + Number(receipt.discountAmount || 0), receipt.currency)}</span></div>
    ${Number(receipt.discountAmount) > 0 ? `<div class="print-line"><span>Bulk discount</span><span>−${formatMoney(receipt.discountAmount, receipt.currency)}</span></div>` : ""}
    <div class="print-line"><span>Taxable subtotal</span><span>${formatMoney(receipt.subtotal, receipt.currency)}</span></div>
    <div class="print-line"><span>GST · 18%</span><span>${formatMoney(receipt.gstAmount, receipt.currency)}</span></div>
    <div class="print-line"><span>Shipping</span><span>${formatMoney(receipt.shippingFee, receipt.currency)}</span></div>
    <div class="print-line print-total"><span>Grand total · ${escapeHtml(receipt.currency)}</span><span>${formatMoney(receipt.grandTotal, receipt.currency)}</span></div>${gstInvoice}`;
}

function isValidGstin(gstin) {
  return /^[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z][1-9A-Z]Z[0-9A-Z]$/.test(String(gstin || "").toUpperCase());
}

function renderInvoice(receipt) {
  if (!receipt.buyerGstin) return "";
  const splitType = receipt.taxSplitType || (receipt.buyerGstin.startsWith("33") ? "CGST_SGST" : "IGST");
  return `<section class="invoice-block">
    <h4>B2B Tax Invoice</h4>
    <p>Buyer GSTIN <strong>${escapeHtml(receipt.buyerGstin)}</strong> · ${isValidGstin(receipt.buyerGstin) ? "Valid format" : "Invalid format"}</p>
    <div class="invoice-row"><span>Taxable value</span><strong>${formatMoney(receipt.subtotal, receipt.currency)}</strong></div>
    ${splitType === "CGST_SGST"
      ? `<div class="invoice-row"><span>CGST + SGST</span><strong>${formatMoney(fromCents(receipt.cgstCents || 0), receipt.currency)} + ${formatMoney(fromCents(receipt.sgstCents || 0), receipt.currency)}</strong></div>`
      : `<div class="invoice-row"><span>IGST</span><strong>${formatMoney(fromCents(receipt.igstCents || 0), receipt.currency)}</strong></div>`}
  </section>`;
}

function renderTimeline(container, status, note, details = [], refundMessage = "") {
  const detailsMarkup = details.length
    ? `<p class="tracker-details">${details.map(escapeHtml).join(" · ")}</p>`
    : "";
  if (status === "CANCELLED") {
    container.innerHTML = `
      <span class="tracker-cancelled-badge">Cancelled</span>
      <p class="tracker-note">${escapeHtml(note || "This order has been cancelled.")}</p>
      ${refundMessage ? `<p class="tracker-refund-message">${escapeHtml(refundMessage)}</p>` : ""}
      ${detailsMarkup}`;
    return;
  }

  const stages = status === "CONFIRMED"
    ? ["CONFIRMED", "SHIPPED", "DELIVERED"]
    : ["PACKED", "SHIPPED", "DELIVERED"];
  const currentIndex = stages.indexOf(status);
  const stageLabels = [
    status === "CONFIRMED" ? "1. Confirmed" : "1. Packed",
    "2. Shipped",
    "3. Delivered"
  ];
  container.innerHTML = `
    <ol class="tracker-timeline">${stageLabels.map((label, index) => `
      <li class="${index <= currentIndex ? "is-complete" : ""} ${index === currentIndex ? "is-current" : ""}">
        <span>${label}</span><small>${index < currentIndex ? "Complete" : index === currentIndex ? "Current status" : "Pending"}</small>
      </li>`).join("")}</ol>
    <p class="tracker-note">${escapeHtml(note || "Order status is being updated.")}</p>
    ${detailsMarkup}`;
}

function isOrderCancellable(order) {
  if (order.demo) {
    const createdAt = Date.parse(order.createdAt || "");
    return ["CREATED", "CONFIRMED"].includes(order.fulfillmentStatus)
      && Number.isFinite(createdAt)
      && Date.now() - createdAt <= 15 * 60 * 1000;
  }
  return order.canCancel === true;
}

function renderCancelControl(container, order) {
  if (!isOrderCancellable(order)) return;
  const button = elements.cancelOrderTemplate.content.firstElementChild.cloneNode(true);
  button.dataset.orderCode = order.orderCode || orderIdFromForm();
  container.append(button);
}

function showCancellationError(button, message) {
  let error = button.parentElement.querySelector(".cancel-order-error");
  if (!error) {
    error = document.createElement("p");
    error.className = "cancel-order-error";
    error.setAttribute("role", "alert");
    button.parentElement.append(error);
  }
  error.textContent = message;
}

async function cancelOrder(button) {
  const orderCode = button.dataset.orderCode;
  if (!orderCode) return;
  const demoOrder = loadDemoOrder(orderCode);
  const confirmation = demoOrder
    ? `Cancel demo order ${orderCode}? This only changes its local demo status.`
    : `Cancel order ${orderCode}? Its items will be returned to available stock.`;
  if (!window.confirm(confirmation)) return;

  button.disabled = true;
  button.textContent = "Cancelling…";
  try {
    let updatedOrder;
    if (demoOrder) {
      updatedOrder = {
        ...demoOrder,
        fulfillmentStatus: "CANCELLED",
        statusNote: "Demo order cancelled locally. No payment or refund was processed.",
        cancellationNote: "Cancelled by customer.",
        cancelledAt: new Date().toISOString(),
        refundStatus: "NOT_APPLICABLE",
        refundMessage: "This demo order was not submitted; no payment or refund is due.",
        canCancel: false
      };
      const demoOrders = JSON.parse(localStorage.getItem(DEMO_ORDERS_STORAGE_KEY) || "{}");
      demoOrders[orderCode] = updatedOrder;
      localStorage.setItem(DEMO_ORDERS_STORAGE_KEY, JSON.stringify(demoOrders));
    } else {
      const response = await fetch(`${API_BASE}/orders/${encodeURIComponent(orderCode)}/cancel`, {
        method: "POST",
        headers: { "Content-Type": "application/json", Accept: "application/json" },
        body: JSON.stringify({})
      });
      const result = await response.json().catch(() => ({}));
      if (!response.ok) {
        throw new Error(result.message || `Order cancellation failed (${response.status}).`);
      }
      updatedOrder = result;
    }

    if (state.activeReceipt?.orderCode === orderCode) {
      state.activeReceipt = { ...state.activeReceipt, ...updatedOrder };
      showReceipt(state.activeReceipt);
    }
    if (elements.trackerOrderId.value.trim() === orderCode) {
      renderOrderTracking(updatedOrder);
    }
    await fetchProducts({ refreshBrands: true });
  } catch (error) {
    console.warn("Order cancellation request failed.", error);
    showCancellationError(button, error.message || "Could not cancel this order. Please try again.");
    button.disabled = false;
    button.textContent = "Cancel order";
  }
}

async function submitOrder(event) {
  event.preventDefault();
  clearCheckoutError();
  if (state.cart.length === 0) return;

  const availability = await ensurePincodeAvailability();
  if (!availability) return;

  const formData = new FormData(elements.checkoutForm);
  const payload = {
    customerName: String(formData.get("customerName") || "").trim(),
    customerEmail: String(formData.get("customerEmail") || "").trim(),
    shippingAddress: String(formData.get("shippingAddress") || "").trim(),
    deliveryPincode: String(formData.get("deliveryPincode") || "").trim(),
    buyerGstin: String(formData.get("buyerGstin") || "").trim().toUpperCase(),
    paymentMethod: String(formData.get("paymentMethod") || ""),
    currency: state.currency,
    items: state.cart.map(({ sku, quantity }) => ({ sku, quantity }))
  };
  if (payload.paymentMethod === "COD" && !availability.codAvailable) {
    showCheckoutError("Cash on delivery is not available for this pincode. Choose another payment method.");
    return;
  }

  elements.checkoutSubmit.disabled = true;
  try {
    if (payload.paymentMethod === "COD") {
      elements.checkoutSubmit.querySelector("span").textContent = "Placing COD order…";
      let response;
      try {
        response = await fetch(`${API_BASE}/orders`, {
          method: "POST",
          headers: { "Content-Type": "application/json", Accept: "application/json" },
          body: JSON.stringify(payload)
        });
      } catch (error) {
        console.warn("Order API unavailable; completing an explicitly marked local demo order.", error);
        await completeOrder(createDemoReceipt(payload));
        return;
      }
      const result = await response.json().catch(() => ({}));
      if (response.status !== 201) {
        showCheckoutError(result.message || result.detail || `The order could not be placed (${response.status}).`);
        return;
      }

      await completeOrder(result);
      return;
    }

    elements.checkoutSubmit.querySelector("span").textContent = "Preparing secure checkout…";
    const response = await fetch(`${API_BASE}/payments/razorpay/order`, {
      method: "POST",
      headers: { "Content-Type": "application/json", Accept: "application/json" },
      body: JSON.stringify(payload)
    });
    const result = await response.json().catch(() => ({}));
    if (response.status !== 200) {
      const message = result.message || result.detail || `Secure checkout could not be started (${response.status}).`;
      showCheckoutError(message);
      return;
    }

    if (typeof window.Razorpay !== "function") {
      throw new Error("Razorpay Checkout could not be loaded. Refresh the page and try again.");
    }

    const checkout = new window.Razorpay({
      key: result.keyId,
      amount: result.amountInSubunits,
      currency: result.currency,
      name: "Innovation Inventory",
      order_id: result.razorpayOrderId,
      prefill: {
        name: result.customerName,
        email: result.customerEmail
      },
      theme: { color: "#0055FF" },
      handler: (paymentResponse) => verifyRazorpayPayment(payload, paymentResponse),
      modal: {
        ondismiss: () => {
          elements.checkoutSubmit.disabled = false;
          elements.checkoutSubmit.querySelector("span").textContent = "Place order";
        }
      }
    });

    checkout.on("payment.failed", (paymentEvent) => {
      const message = paymentEvent.error?.description
        || paymentEvent.error?.reason
        || "Payment failed. Please try another payment method.";
      showCheckoutError(message);
    });
    checkout.open();
  } catch (error) {
    console.error("Checkout request failed.", error);
    showCheckoutError(error.message || "Could not connect to the checkout service. Your manifest is saved; please try again.");
  } finally {
    elements.checkoutSubmit.disabled = false;
    elements.checkoutSubmit.querySelector("span").textContent = "Place order";
  }
}

function fallbackPincodeAvailability(pincode) {
  const rule = [
    { prefix: "110", etaMinDays: 2, etaMaxDays: 4, hubName: "Delhi Hub" },
    { prefix: "400", etaMinDays: 2, etaMaxDays: 4, hubName: "Mumbai Hub" },
    { prefix: "560", etaMinDays: 2, etaMaxDays: 4, hubName: "Bengaluru Hub" },
    { prefix: "600", etaMinDays: 3, etaMaxDays: 5, hubName: "Chennai Hub" },
    { prefix: "700", etaMinDays: 3, etaMaxDays: 5, hubName: "Kolkata Hub" }
  ].find((entry) => pincode.startsWith(entry.prefix));
  return {
    pincode,
    serviceable: Boolean(rule),
    codAvailable: Boolean(rule),
    etaMinDays: rule ? rule.etaMinDays : 7,
    etaMaxDays: rule ? rule.etaMaxDays : 12,
    hubName: rule ? rule.hubName : "Availability not confirmed"
  };
}

function formatDeliveryWindow(minDays, maxDays) {
  const dateLabel = (days) => {
    const date = new Date();
    date.setDate(date.getDate() + days);
    return new Intl.DateTimeFormat("en-IN", { day: "numeric", month: "short" }).format(date);
  };
  return `${dateLabel(minDays)}–${dateLabel(maxDays)}`;
}

async function checkPincode() {
  const pincode = elements.deliveryPincode.value.trim();
  if (!/^\d{6}$/.test(pincode)) {
    state.pincodeAvailability = null;
    elements.pincodeResult.textContent = "Enter a valid 6-digit Indian pincode.";
    elements.pincodeResult.className = "pincode-result is-error";
    return null;
  }

  elements.pincodeResult.textContent = "Checking serviceability…";
  elements.pincodeResult.className = "pincode-result";
  try {
    const response = await fetch(`${API_BASE}/shipping/pincode/${encodeURIComponent(pincode)}`);
    if (!response.ok) throw new Error(`Pincode lookup failed (${response.status}).`);
    state.pincodeAvailability = await response.json();
  } catch (error) {
    console.warn("Pincode API unavailable; using local delivery rules.", error);
    state.pincodeAvailability = fallbackPincodeAvailability(pincode);
    state.pincodeAvailability.offlineEstimate = true;
  }

  const result = state.pincodeAvailability;
  const delivery = result.serviceable
    ? `Estimated delivery ${formatDeliveryWindow(result.etaMinDays, result.etaMaxDays)}`
    : `Delivery service is not confirmed (${formatDeliveryWindow(result.etaMinDays, result.etaMaxDays)} estimate)`;
  elements.pincodeResult.textContent = `${result.offlineEstimate ? "Offline estimate · " : ""}${result.codAvailable ? "COD available" : "Prepaid only"} · ${delivery} · ${result.hubName}`;
  elements.pincodeResult.className = `pincode-result ${result.codAvailable ? "is-success" : "is-warning"}`;
  return result;
}

async function ensurePincodeAvailability() {
  const pincode = elements.deliveryPincode.value.trim();
  if (state.pincodeAvailability && state.pincodeAvailability.pincode === pincode) {
    return state.pincodeAvailability;
  }
  const result = await checkPincode();
  if (!result) {
    elements.deliveryPincode.focus();
    return null;
  }
  return result;
}

function createDemoReceipt(payload) {
  const totals = calculateTotals(state.cart, payload.currency);
  const items = state.cart.map((item) => {
    const discountPercent = bulkDiscountPercent(item.quantity);
    const discountAmount = fromCents(percentageCents(
      toCents(productPrice(item, payload.currency)) * item.quantity,
      discountPercent
    ));
    const lineGross = toCents(productPrice(item, payload.currency)) * item.quantity;
    return {
      sku: item.sku,
      name: item.name,
      quantity: item.quantity,
      unitPrice: productPrice(item, payload.currency),
      unitDiscount: fromCents(percentageCents(toCents(productPrice(item, payload.currency)), discountPercent)),
      discountAmount,
      bulkDiscountPercent: discountPercent,
      lineTotal: fromCents(lineGross - toCents(discountAmount))
    };
  });
  const gstCents = toCents(totals.gstAmount);
  const isIntraState = payload.buyerGstin.startsWith("33");
  const cgstCents = payload.buyerGstin ? Math.floor(gstCents / 2) : 0;
  const sgstCents = payload.buyerGstin && isIntraState ? gstCents - cgstCents : 0;
  return {
    ...totals,
    orderCode: `DEMO-${Date.now()}`,
    customerName: payload.customerName,
    customerEmail: payload.customerEmail,
    shippingAddress: payload.shippingAddress,
    currency: payload.currency,
    createdAt: new Date().toISOString(),
    items,
    buyerGstin: payload.buyerGstin || null,
    taxSplitType: payload.buyerGstin ? (isIntraState ? "CGST_SGST" : "IGST") : null,
    cgstCents: payload.buyerGstin && isIntraState ? cgstCents : 0,
    sgstCents,
    igstCents: payload.buyerGstin && !isIntraState ? gstCents : 0,
    fulfillmentStatus: "CONFIRMED",
    statusNote: "This offline demo order was not submitted to the store.",
    canCancel: true,
    demo: true
  };
}

async function completeOrder(receipt) {
  if (receipt.demo) {
    try {
      const saved = JSON.parse(localStorage.getItem(DEMO_ORDERS_STORAGE_KEY) || "{}");
      saved[receipt.orderCode] = receipt;
      localStorage.setItem(DEMO_ORDERS_STORAGE_KEY, JSON.stringify(saved));
    } catch (error) {
      console.error("Could not save the demo order for later tracking.", error);
    }
  }
  state.cart = [];
  saveCart();
  renderCart();
  showReceipt(receipt);
  await fetchProducts({ refreshBrands: true });
}

async function verifyRazorpayPayment(checkoutPayload, paymentResponse) {
  clearCheckoutError();
  elements.checkoutSubmit.disabled = true;
  elements.checkoutSubmit.querySelector("span").textContent = "Verifying payment…";

  try {
    const response = await fetch(`${API_BASE}/payments/razorpay/verify`, {
      method: "POST",
      headers: { "Content-Type": "application/json", Accept: "application/json" },
      body: JSON.stringify({
        ...checkoutPayload,
        razorpayOrderId: paymentResponse.razorpay_order_id,
        razorpayPaymentId: paymentResponse.razorpay_payment_id,
        razorpaySignature: paymentResponse.razorpay_signature
      })
    });
    const result = await response.json().catch(() => ({}));
    if (response.status !== 201) {
      showCheckoutError(result.message || result.detail || `Payment verification failed (${response.status}).`);
      return;
    }

    await completeOrder(result);
  } catch (error) {
    console.error("Payment verification request failed.", error);
    showCheckoutError("Payment was received, but confirmation could not be reached. Keep your payment ID and contact support.");
  } finally {
    elements.checkoutSubmit.disabled = false;
    elements.checkoutSubmit.querySelector("span").textContent = "Place order";
  }
}

function csvEscape(value) {
  const text = String(value);
  return /[",\r\n]/.test(text) ? `"${text.replaceAll('"', '""')}"` : text;
}

function exportBomCsv() {
  if (state.cart.length === 0) {
    elements.bomMessage.textContent = "Add items to your manifest before exporting.";
    return;
  }
  const priceKey = state.currency === "INR" ? "priceInr" : "priceUsd";
  const rows = [
    ["SKU", "Product Name", "Quantity", "Unit Price", "Bulk Discount %", "Line Total"],
    ...state.cart.map((item) => {
      const percent = bulkDiscountPercent(item.quantity);
      const grossCents = toCents(item[priceKey]) * item.quantity;
      const discountCents = percentageCents(grossCents, percent);
      return [
        item.sku,
        item.name,
        item.quantity,
        Number(item[priceKey]).toFixed(2),
        percent,
        fromCents(grossCents - discountCents).toFixed(2)
      ];
    })
  ];
  const csv = rows.map((row) => row.map(csvEscape).join(",")).join("\r\n");
  const url = URL.createObjectURL(new Blob(["\uFEFF", csv], { type: "text/csv;charset=utf-8" }));
  const link = document.createElement("a");
  link.href = url;
  link.download = `innovation-inventory-bom-${state.currency.toLowerCase()}.csv`;
  link.click();
  URL.revokeObjectURL(url);
  elements.bomMessage.textContent = "BOM CSV exported.";
}

function parseCsv(text) {
  const rows = [];
  let row = [];
  let value = "";
  let quoted = false;
  for (let index = 0; index < text.length; index += 1) {
    const character = text[index];
    if (quoted && character === '"' && text[index + 1] === '"') {
      value += '"';
      index += 1;
    } else if (character === '"') {
      quoted = !quoted;
    } else if (!quoted && character === ",") {
      row.push(value);
      value = "";
    } else if (!quoted && (character === "\n" || character === "\r")) {
      if (character === "\r" && text[index + 1] === "\n") index += 1;
      row.push(value);
      rows.push(row);
      row = [];
      value = "";
    } else {
      value += character;
    }
  }
  if (value.length || row.length) {
    row.push(value);
    rows.push(row);
  }
  if (quoted) throw new Error("CSV contains an unterminated quoted field.");
  return rows;
}

async function importBomCsv(file) {
  elements.bomMessage.textContent = "";
  try {
    const rows = parseCsv((await file.text()).replace(/^\uFEFF/, ""));
    if (rows.length < 2) throw new Error("CSV must include a header and at least one product row.");
    const headers = rows[0].map((value) => value.trim().toLowerCase());
    const skuIndex = headers.indexOf("sku");
    const quantityIndex = headers.indexOf("quantity");
    if (skuIndex < 0 || quantityIndex < 0) throw new Error("CSV needs SKU and Quantity columns.");
    const products = [...state.allProducts, ...FALLBACK_PRODUCTS];
    let imported = 0;
    let skipped = 0;
    for (const row of rows.slice(1)) {
      const sku = String(row[skuIndex] || "").trim();
      const quantity = Number(String(row[quantityIndex] || "").trim());
      if (!sku && !quantity) continue;
      if (!sku || !Number.isInteger(quantity) || quantity < 1) {
        skipped += 1;
        continue;
      }
      const product = products.find((entry) => entry.sku.toLowerCase() === sku.toLowerCase());
      if (!product || Number(product.stockQty) < 1) {
        skipped += 1;
        continue;
      }
      const existing = state.cart.find((item) => item.sku === product.sku);
      const currentQuantity = existing ? existing.quantity : 0;
      const adjustedQuantity = Math.min(Number(product.stockQty), currentQuantity + quantity);
      if (existing) {
        existing.quantity = adjustedQuantity;
        existing.stockQty = Number(product.stockQty);
      } else {
        state.cart.push({
          sku: product.sku,
          name: product.name,
          image: resolveProductImage(product),
          priceInr: Number(product.priceInr) || 0,
          priceUsd: Number(product.priceUsd) || 0,
          stockQty: Number(product.stockQty),
          quantity: adjustedQuantity
        });
      }
      if (adjustedQuantity < currentQuantity + quantity) skipped += 1;
      imported += 1;
    }
    saveCart();
    renderCart();
    elements.bomMessage.textContent = `${imported} row${imported === 1 ? "" : "s"} imported${skipped ? `; ${skipped} skipped or adjusted for stock` : ""}.`;
  } catch (error) {
    console.error("Could not import BOM CSV.", error);
    elements.bomMessage.textContent = error.message || "Could not read this BOM CSV file.";
  }
}

async function trackOrder(event) {
  event.preventDefault();
  const orderId = elements.trackerOrderId.value.trim();
  if (!orderId) return;
  elements.trackerResult.hidden = false;
  elements.trackerResult.setAttribute("aria-busy", "true");
  elements.trackerResult.innerHTML = '<p class="dialog-loading" role="status">Looking up order…</p>';
  try {
    const response = await fetch(`${API_BASE}/orders/${encodeURIComponent(orderId)}/track`);
    const result = await response.json().catch(() => ({}));
    if (!response.ok) throw new Error(result.message || `Order lookup failed (${response.status}).`);
    renderOrderTracking(result);
  } catch (error) {
    const demoOrder = loadDemoOrder(orderId);
    if (demoOrder) {
      renderOrderTracking(demoOrder);
    } else {
      console.warn("Order tracking request failed.", error);
      elements.trackerResult.innerHTML = `<p class="tracker-error" role="alert">${escapeHtml(error.message || "Could not retrieve this order.")}</p>`;
    }
  } finally {
    elements.trackerResult.setAttribute("aria-busy", "false");
  }
}

function loadDemoOrder(orderId) {
  if (!orderId.startsWith("DEMO-")) return null;
  try {
    const demoOrders = JSON.parse(localStorage.getItem(DEMO_ORDERS_STORAGE_KEY) || "{}");
    return demoOrders[orderId] || null;
  } catch (error) {
    console.error("Could not read saved demo orders.", error);
    return null;
  }
}

function renderOrderTracking(order) {
  const details = [
    ...(order.items || []).map((item) => `${item.quantity} × ${item.name}`),
    order.grandTotal ? formatMoney(order.grandTotal, order.currency) : ""
  ].filter(Boolean);
  elements.trackerResult.innerHTML = `<h3>${escapeHtml(order.orderCode || orderIdFromForm())}</h3>`;
  const timeline = document.createElement("div");
  renderTimeline(
    timeline,
    order.fulfillmentStatus || "PACKED",
    order.statusNote || "Your order is packed and being prepared for dispatch.",
    details,
    order.refundMessage
  );
  elements.trackerResult.append(timeline);
  renderCancelControl(elements.trackerResult, order);
}

function orderIdFromForm() {
  return elements.trackerOrderId.value.trim();
}

function setCurrency() {
  state.currency = state.currency === "INR" ? "USD" : "INR";
  const symbol = state.currency === "INR" ? "₹" : "$";
  elements.currencyLabel.innerHTML = `${state.currency} <b>${symbol}</b>`;
  elements.currencyToggle.setAttribute("aria-label", `Switch currency. Current currency: ${state.currency}`);
  renderProducts();
  renderCart();
  if (state.activeReceipt) {
    renderTotals(elements.receiptTotals, {
      subtotal: state.activeReceipt.subtotal,
      discountAmount: state.activeReceipt.discountAmount || 0,
      gstAmount: state.activeReceipt.gstAmount,
      shippingFee: state.activeReceipt.shippingFee,
      grandTotal: state.activeReceipt.grandTotal
    }, { compact: true, currency: state.activeReceipt.currency });
  }
}

function updateCategory(category) {
  state.category = category;
  elements.categoryNav.querySelectorAll(".category-pill").forEach((button) => {
    const selected = button.dataset.category === category;
    button.classList.toggle("is-active", selected);
    button.setAttribute("aria-pressed", String(selected));
  });
  fetchProducts();
}

function clearFilters() {
  state.category = "";
  state.brand = "";
  state.inStock = false;
  state.query = "";
  elements.searchInput.value = "";
  elements.brandSelect.value = "";
  elements.inStockOnly.checked = false;
  updateCategory("");
}

function attachEvents() {
  document.addEventListener("scroll", hideQuickReview, { capture: true, passive: true });
  window.addEventListener("resize", hideQuickReview, { passive: true });
  elements.categoryNav.querySelectorAll(".category-pill").forEach((button) => {
    button.setAttribute("aria-pressed", String(button.classList.contains("is-active")));
    button.addEventListener("click", () => updateCategory(button.dataset.category));
  });
  elements.brandSelect.addEventListener("change", () => {
    state.brand = elements.brandSelect.value;
    fetchProducts();
  });
  elements.inStockOnly.addEventListener("change", () => {
    state.inStock = elements.inStockOnly.checked;
    fetchProducts();
  });
  elements.searchInput.addEventListener("input", () => {
    window.clearTimeout(state.searchTimer);
    state.searchTimer = window.setTimeout(() => {
      state.query = elements.searchInput.value;
      fetchProducts();
    }, 250);
  });
  elements.searchInput.addEventListener("keydown", (event) => {
    if ((event.metaKey || event.ctrlKey) && event.key.toLowerCase() === "k") {
      event.preventDefault();
      elements.searchInput.focus();
    }
  });
  elements.currencyToggle.addEventListener("click", setCurrency);
  elements.manifestTrigger.addEventListener("click", openDrawer);
  elements.drawerClose.addEventListener("click", closeDrawer);
  elements.drawerScrim.addEventListener("click", closeDrawer);
  elements.checkoutForm.addEventListener("submit", submitOrder);
  elements.pincodeCheck.addEventListener("click", checkPincode);
  elements.deliveryPincode.addEventListener("input", () => {
    if (state.pincodeAvailability?.pincode !== elements.deliveryPincode.value.trim()) {
      state.pincodeAvailability = null;
      elements.pincodeResult.textContent = "";
      elements.pincodeResult.className = "pincode-result";
    }
  });
  document.querySelector("#buyer-gstin").addEventListener("input", (event) => {
    event.target.value = event.target.value.toUpperCase();
  });
  elements.bomExport.addEventListener("click", exportBomCsv);
  elements.bomImport.addEventListener("change", () => {
    const file = elements.bomImport.files?.[0];
    if (file) importBomCsv(file);
    elements.bomImport.value = "";
  });
  elements.compareOpen.addEventListener("click", openComparison);
  elements.compareClear.addEventListener("click", () => {
    state.compareSkus = [];
    try {
      localStorage.removeItem(COMPARE_STORAGE_KEY);
    } catch (error) {
      console.error("Could not clear the saved comparison selection.", error);
    }
    updateCompareTray();
    renderProducts();
  });
  elements.compareClose.addEventListener("click", () => elements.compareDialog.close());
  elements.compareDialog.addEventListener("click", (event) => {
    if (event.target === elements.compareDialog) elements.compareDialog.close();
  });
  elements.trackerForm.addEventListener("submit", trackOrder);
  document.addEventListener("click", (event) => {
    if (!(event.target instanceof Element)) return;
    const button = event.target.closest("[data-cancel-order]");
    if (button) cancelOrder(button);
  });
  elements.datasheetClose.addEventListener("click", () => elements.datasheetDialog.close());
  elements.datasheetDialog.addEventListener("click", (event) => {
    if (event.target === elements.datasheetDialog) {
      elements.datasheetDialog.close();
    }
  });
  elements.clearFilters.addEventListener("click", clearFilters);
  elements.newOrder.addEventListener("click", () => {
    elements.receiptPanel.hidden = true;
    elements.checkoutPanel.hidden = true;
    elements.cartEmpty.hidden = false;
    closeDrawer();
  });
  elements.copyOrderId.addEventListener("click", async () => {
    if (!state.activeReceipt) return;
    try {
      await navigator.clipboard.writeText(state.activeReceipt.orderCode);
      elements.copyOrderId.textContent = "Copied";
      window.setTimeout(() => { elements.copyOrderId.textContent = "Copy ID"; }, 1600);
    } catch (error) {
      console.error("Could not copy the order ID.", error);
      showCheckoutError("Your browser could not copy the order ID. Select and copy it manually.");
    }
  });
  elements.printReceipt.addEventListener("click", () => window.print());
  document.addEventListener("keydown", (event) => {
    if (event.key === "Escape" && elements.drawer.classList.contains("is-open")) {
      closeDrawer();
    }
  });
}

function initialize() {
  attachEvents();
  updateCompareTray();
  renderCart();
  fetchProducts({ refreshBrands: true });
}

initialize();