document.addEventListener("DOMContentLoaded", () => {
  const nav = document.querySelector(".navbar-og");
  window.addEventListener("scroll", () => nav?.classList.toggle("scrolled", window.scrollY > 12), { passive: true });
  const current = location.pathname;
  document.querySelectorAll(".navbar-og a.nav-link").forEach(link => {
    if (link.getAttribute("href") === current) link.classList.add("active");
  });
  const modal = document.getElementById("productModal");
  modal?.addEventListener("show.bs.modal", event => {
    const button = event.relatedTarget;
    if (!button) return;
    document.getElementById("pmId").value = button.dataset.productId;
    document.getElementById("pmTitle").textContent = button.dataset.title;
    document.getElementById("pmPrice").textContent = "S/ " + Number(button.dataset.price).toFixed(2);
    const image = document.getElementById("pmCover");
    image.src = button.dataset.image;
    image.alt = "Portada de " + button.dataset.title;
    const quantity = document.getElementById("pmQty");
    quantity.value = 1;
    quantity.max = Math.min(9, Number(button.dataset.stock));
  });
  document.querySelectorAll("form[data-confirm]").forEach(form => {
    form.addEventListener("submit", event => {
      if (!window.confirm(form.dataset.confirm)) event.preventDefault();
    });
  });
  document.querySelectorAll("[data-print]").forEach(button => button.addEventListener("click", () => window.print()));
  const cover = document.getElementById("imagen");
  const file = document.getElementById("portada");
  const preview = document.getElementById("coverPreview");
  let previewUrl;
  cover?.addEventListener("change", () => { if (preview) preview.src = cover.value; });
  file?.addEventListener("change", () => {
    if (previewUrl) URL.revokeObjectURL(previewUrl);
    if (file.files[0] && preview) { previewUrl = URL.createObjectURL(file.files[0]); preview.src = previewUrl; }
  });
  const checkout = document.getElementById("checkoutForm");
  const zone = document.getElementById("zona");
  function updateShipping() {
    if (!checkout || !zone) return;
    const subtotal = Number(checkout.dataset.subtotal);
    const shipping = subtotal >= 150 ? 0 : zone.value === "provincia" ? 15 : 10;
    document.getElementById("checkoutShipping").textContent = "S/ " + shipping.toFixed(2);
    document.getElementById("checkoutTotal").textContent = "S/ " + (subtotal + shipping).toFixed(2);
  }
  zone?.addEventListener("change", updateShipping);
  updateShipping();
  if (checkout) {
    const radios = checkout.querySelectorAll('input[name="metodoPago"]');
    const storageKey = "obsidian-pago-demo-" + checkout.dataset.usuario;
    const fields = ["titular", "vencimiento", "documento", "celularYape"];
    function showPanel(id, visible) {
      const panel = document.getElementById(id);
      panel.hidden = !visible;
      panel.querySelectorAll("input").forEach(input => {
        input.disabled = !visible;
        input.required = visible && input.dataset.obligatorio === "true";
      });
    }
    function updatePayment() {
      const type = checkout.querySelector('input[name="metodoPago"]:checked')?.value;
      const yape = type === "yape";
      showPanel("cardFields", !yape);
      showPanel("yapeFields", yape);
      document.getElementById("cardFormTitle").textContent = type === "debito" ? "Agrega una tarjeta de débito" : "Agrega una tarjeta de crédito";
    }
    radios.forEach(radio => radio.addEventListener("change", updatePayment));
    const number = document.getElementById("numeroTarjeta");
    const holder = document.getElementById("titular");
    const expiry = document.getElementById("vencimiento");
    number.addEventListener("input", () => {
      number.value = number.value.replace(/\D/g, "").slice(0, 19).replace(/(.{4})(?=.)/g, "$1 ");
      document.getElementById("cardPreviewNumber").textContent = number.value || "•••• •••• •••• ••••";
    });
    holder.addEventListener("input", () => {
      document.getElementById("cardPreviewName").textContent = holder.value.toUpperCase() || "NOMBRE DEL TITULAR";
    });
    expiry.addEventListener("input", () => {
      expiry.value = expiry.value.replace(/\D/g, "").slice(0, 4).replace(/^(\d{2})(\d)/, "$1/$2");
      document.getElementById("cardPreviewExpiry").textContent = expiry.value || "MM/AA";
    });
    function rememberPayment() {
      const values = { metodoPago: checkout.querySelector('input[name="metodoPago"]:checked')?.value };
      fields.forEach(id => { values[id] = document.getElementById(id).value; });
      try { sessionStorage.setItem(storageKey, JSON.stringify(values)); } catch (_) {}
    }
    try {
      const values = JSON.parse(sessionStorage.getItem(storageKey) || "{}");
      fields.forEach(id => {
        if (typeof values[id] === "string") document.getElementById(id).value = values[id];
      });
      if (values.metodoPago) radios.forEach(radio => { radio.checked = radio.value === values.metodoPago; });
    } catch (_) {}
    checkout.addEventListener("input", rememberPayment);
    checkout.addEventListener("change", rememberPayment);
    checkout.addEventListener("submit", rememberPayment);
    updatePayment();
    [number, holder, expiry].forEach(input => input.dispatchEvent(new Event("input", {bubbles:true})));
  }
  document.querySelectorAll('form[action="/logout"]').forEach(form => form.addEventListener("submit", () => {
    try {
      Object.keys(sessionStorage).filter(key => key.startsWith("obsidian-pago-demo-")).forEach(key => sessionStorage.removeItem(key));
    } catch (_) {}
  }));
});
document.addEventListener("click", event => {
  const cover = event.target.closest("[data-description]");
  if (cover) cover.setAttribute("aria-expanded", cover.classList.toggle("description-open"));
});
document.addEventListener("keydown", event => {
  if (event.key === "Escape") document.querySelectorAll(".description-open").forEach(cover => {
    cover.classList.remove("description-open"); cover.setAttribute("aria-expanded", "false");
  });
});
