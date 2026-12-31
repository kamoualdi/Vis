document.addEventListener("DOMContentLoaded", () => {
  // 1. Variant / Pack Selection
  const variantOptions = document.querySelectorAll(".variant-option");
  const displayPrice = document.getElementById("display-price");
  const displayOldPrice = document.getElementById("display-old-price");
  let selectedPackLabel = "جرافة واحدة (299 درهم)";

  variantOptions.forEach((option) => {
    option.addEventListener("click", () => {
      variantOptions.forEach((el) => el.classList.remove("active"));
      option.classList.add("active");

      const radio = option.querySelector('input[type="radio"]');
      if (radio) radio.checked = true;

      const price = option.dataset.price;
      const oldPrice = option.dataset.old;
      selectedPackLabel = option.dataset.pack;

      displayPrice.textContent = `${price} درهم`;
      displayOldPrice.textContent = `${oldPrice} درهم`;
    });
  });

  // 2. FAQ Accordion
  const faqItems = document.querySelectorAll(".faq-item");
  faqItems.forEach((item) => {
    const btn = item.querySelector(".faq-question");
    btn.addEventListener("click", () => {
      const isOpen = item.classList.contains("open");
      faqItems.forEach((other) => {
        other.classList.remove("open");
        other.querySelector(".faq-question").setAttribute("aria-expanded", "false");
      });
      if (!isOpen) {
        item.classList.add("open");
        btn.setAttribute("aria-expanded", "true");
      }
    });
  });

  // 3. COD Form Validation & Submission
  const form = document.getElementById("cod-form");
  const nameInput = document.getElementById("customer-name");
  const phoneInput = document.getElementById("customer-phone");
  const cityInput = document.getElementById("customer-city");

  const errorName = document.getElementById("error-name");
  const errorPhone = document.getElementById("error-phone");
  const errorCity = document.getElementById("error-city");

  const modal = document.getElementById("confirmation-modal");
  const modalSummary = document.getElementById("modal-summary");
  const closeModalBtn = document.getElementById("close-modal-btn");

  const clearErrors = () => {
    [nameInput, phoneInput, cityInput].forEach((input) => input.classList.remove("invalid"));
    [errorName, errorPhone, errorCity].forEach((el) => (el.textContent = ""));
  };

  form.addEventListener("submit", (e) => {
    e.preventDefault();
    clearErrors();

    let isValid = true;
    const nameVal = nameInput.value.trim();
    const phoneVal = phoneInput.value.trim().replace(/\s+/g, "");
    const cityVal = cityInput.value.trim();

    if (nameVal.length < 2) {
      nameInput.classList.add("invalid");
      errorName.textContent = "المرجو إدخال الاسم الكامل";
      isValid = false;
    }

    if (!/^(0|\+212)[5-7]\d{8}$/.test(phoneVal) && phoneVal.length < 9) {
      phoneInput.classList.add("invalid");
      errorPhone.textContent = "المرجو إدخال رقم هاتف مغربي صحيح";
      isValid = false;
    }

    if (cityVal.length < 2) {
      cityInput.classList.add("invalid");
      errorCity.textContent = "المرجو إدخال المدينة والعنوان";
      isValid = false;
    }

    if (!isValid) return;

    modalSummary.innerHTML = `
      <div><strong>العرض:</strong> ${selectedPackLabel}</div>
      <div><strong>الاسم:</strong> ${nameVal}</div>
      <div><strong>الهاتف:</strong> <span dir="ltr">${phoneVal}</span></div>
      <div><strong>المدينة والعنوان:</strong> ${cityVal}</div>
    `;

    modal.hidden = false;
    form.reset();
  });

  closeModalBtn.addEventListener("click", () => {
    modal.hidden = true;
  });

  modal.addEventListener("click", (e) => {
    if (e.target === modal) {
      modal.hidden = true;
    }
  });
});
