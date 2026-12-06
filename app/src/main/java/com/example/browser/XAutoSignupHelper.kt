package com.example.browser

object XAutoSignupHelper {

    fun isXUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val low = url.lowercase()
        return low.contains("x.com") || low.contains("twitter.com")
    }

    fun buildToggleFlagScript(enabled: Boolean): String {
        return """
            (function() {
              try {
                window.__blastXAutoEnabled = Boolean($enabled);
                if ($enabled && typeof window.__blastXRunAutoStep === 'function') {
                  window.__blastXRunAutoStep();
                }
              } catch (_) {}
            })();
        """.trimIndent()
    }

    fun buildInstallScript(enabled: Boolean): String {
        return """
            (function() {
              try {
                window.__blastXAutoEnabled = Boolean($enabled);
                if (window.__blastXAutoInstalled) {
                  if ($enabled && typeof window.__blastXRunAutoStep === 'function') {
                    window.__blastXRunAutoStep();
                  }
                  return;
                }
                window.__blastXAutoInstalled = true;

                const BD_NAMES = [
                  "Tahmid Hasan", "Nusrat Jahan", "Tanvir Ahmed", "Farhana Akter",
                  "Rafiqul Islam", "Sadia Afrin", "Mehedi Hasan", "Tasnim Tabassum",
                  "Shakib Mahmud", "Mim Akter", "Rashedul Karim", "Sumaiya Rahman",
                  "Naimur Rahman", "Jannatul Ferdous", "Ariful Islam", "Mahmudul Hasan",
                  "Nadia Sultana", "Sabbir Hossain", "Lamia Islam", "Asifur Rahman",
                  "Fariha Tasnim", "Tariqul Islam", "Tanjila Khatun", "Kamrul Hasan",
                  "Sharmin Sultana", "Hasibul Islam", "Maliha Chowdhury", "Mushfiqur Rahman",
                  "Afia Anjum", "Shakil Ahmed", "Raisa Tabassum", "Imran Hossain",
                  "Nishat Tasnim", "Ashraful Alam", "Samira Khan", "Fahim Chowdhury",
                  "Tania Akter", "Rakibul Hasan", "Mehzabin Chowdhury", "Sohel Rana",
                  "Sabina Yasmin", "Jubayer Ahmed", "Nafisa Rahman", "Habibur Rahman",
                  "Ayesha Siddika", "Touhidul Islam", "Rima Akter", "Zahid Hasan",
                  "Monira Begum", "Saiful Islam", "Tahmina Akter", "Mahfuzur Rahman"
                ];

                const MONTHS = [
                  "January", "February", "March", "April", "May", "June",
                  "July", "August", "September", "October", "November", "December"
                ];

                let activeCycleId = -1;
                let pickedFullName = '';
                let pickedDob = null;
                let emailFilledAt = 0;
                let signupOtpReqAt = 0;
                let signupOtpFilledAt = 0;
                let dobSubmittedAt = 0;
                let accountFilledAt = 0;
                let privacyClickedAt = 0;
                let loginVerificationNavAt = 0;
                let authAppClickedAt = 0;
                let sendCodeClickedAt = 0;
                let twoFaOtpReqAt = 0;
                let twoFaOtpFilledAt = 0;
                let twoFaLastErrorText = '';
                let qrCaptureAttemptAt = 0;
                let qrNextClickedAt = 0;
                let cantScanClickedAt = 0;
                let totpSubmittedAt = 0;
                let doneClickedAt = 0;
                let completedReported = false;
                let lastCreateAccClickAt = 0;

                function resetCycleState(newCid) {
                  activeCycleId = newCid;
                  pickedFullName = BD_NAMES[Math.floor(Math.random() * BD_NAMES.length)];
                  const now = new Date();
                  const age = 21 + Math.floor(Math.random() * 17); // strictly > 20 years (21..37)
                  const year = now.getFullYear() - age;
                  const month = 1 + Math.floor(Math.random() * 12);
                  const day = 1 + Math.floor(Math.random() * 28);
                  pickedDob = { year, month, day };
                  emailFilledAt = 0;
                  signupOtpReqAt = 0;
                  signupOtpFilledAt = 0;
                  dobSubmittedAt = 0;
                  accountFilledAt = 0;
                  privacyClickedAt = 0;
                  loginVerificationNavAt = 0;
                  authAppClickedAt = 0;
                  sendCodeClickedAt = 0;
                  twoFaOtpReqAt = 0;
                  twoFaOtpFilledAt = 0;
                  twoFaLastErrorText = '';
                  qrCaptureAttemptAt = 0;
                  qrNextClickedAt = 0;
                  cantScanClickedAt = 0;
                  totpSubmittedAt = 0;
                  doneClickedAt = 0;
                  completedReported = false;
                  lastCreateAccClickAt = 0;
                }

                function readState() {
                  try {
                    if (window.BlastAutoBridge && typeof window.BlastAutoBridge.getXStateJson === 'function') {
                      const raw = window.BlastAutoBridge.getXStateJson();
                      if (raw) return JSON.parse(raw);
                    }
                  } catch (_) {}
                  return { xAutoEnabled: false };
                }

                function isVisible(el) {
                  if (!el || !el.isConnected) return false;
                  try {
                    let cur = el;
                    while (cur && cur !== document.body && cur !== document.documentElement) {
                      if (cur.hasAttribute('hidden') || cur.hasAttribute('inert')) return false;
                      if (cur.getAttribute('aria-hidden') === 'true') return false;
                      const st = window.getComputedStyle(cur);
                      if (st.display === 'none' || st.visibility === 'hidden' || parseFloat(st.opacity) === 0) return false;
                      cur = cur.parentElement;
                    }
                    const r = el.getBoundingClientRect();
                    return r.width >= 4 && r.height >= 4 && r.right > 0 && r.left < (window.innerWidth || 500);
                  } catch (_) {
                    return false;
                  }
                }

                function isDisabled(el) {
                  if (!el) return true;
                  try {
                    if (el.disabled === true || el.hasAttribute('disabled')) return true;
                    if (el.getAttribute('aria-disabled') === 'true') return true;
                    if (el.closest('[aria-disabled="true"]')) return true;
                    const st = window.getComputedStyle(el);
                    if (st.pointerEvents === 'none') return true;
                    if (parseFloat(st.opacity) < 0.65) return true;
                    const bg = st.backgroundColor || '';
                    if (bg.includes('0.5)') && el.getAttribute('role') === 'button') return true;
                  } catch (_) {}
                  return false;
                }

                function getBtnText(el) {
                  return (el ? (el.innerText || el.textContent || el.getAttribute('aria-label') || '') : '')
                    .replace(/\s+/g, ' ')
                    .trim();
                }

                function setReactValue(el, val) {
                  if (!el) return false;
                  try {
                    const tag = (el.tagName || '').toUpperCase();
                    const proto = tag === 'SELECT'
                      ? HTMLSelectElement.prototype
                      : (tag === 'TEXTAREA' ? HTMLTextAreaElement.prototype : HTMLInputElement.prototype);
                    const desc = Object.getOwnPropertyDescriptor(proto, 'value');
                    if (el._valueTracker) {
                      el._valueTracker.setValue(val === '' ? '__blast_prev__' : '');
                    }
                    try { el.focus(); } catch (_) {}
                    if (desc && desc.set) {
                      desc.set.call(el, val);
                    } else {
                      el.value = val;
                    }
                    try {
                      el.dispatchEvent(new InputEvent('input', { bubbles: true, cancelable: true, inputType: 'insertText', data: String(val) }));
                    } catch (_) {
                      el.dispatchEvent(new Event('input', { bubbles: true, cancelable: true }));
                    }
                    el.dispatchEvent(new Event('change', { bubbles: true, cancelable: true }));
                    el.dispatchEvent(new Event('blur', { bubbles: true }));
                    return true;
                  } catch (_) {
                    return false;
                  }
                }

                function dispatchFullTap(el) {
                  if (!el || !el.isConnected) return false;
                  try {
                    el.scrollIntoView({ block: 'center', behavior: 'instant' });
                  } catch (_) {}
                  try {
                    const r = el.getBoundingClientRect();
                    const cx = Math.round(r.left + r.width / 2);
                    const cy = Math.round(r.top + r.height / 2);
                    const opts = { bubbles: true, cancelable: true, view: window, clientX: cx, clientY: cy };
                    try { el.dispatchEvent(new PointerEvent('pointerdown', Object.assign({ pointerId: 1, pointerType: 'touch', isPrimary: true }, opts))); } catch (_) {}
                    try { el.dispatchEvent(new MouseEvent('mousedown', opts)); } catch (_) {}
                    try { el.dispatchEvent(new PointerEvent('pointerup', Object.assign({ pointerId: 1, pointerType: 'touch', isPrimary: true }, opts))); } catch (_) {}
                    try { el.dispatchEvent(new MouseEvent('mouseup', opts)); } catch (_) {}
                    el.click();
                    return true;
                  } catch (_) {
                    try { el.click(); return true; } catch (__) { return false; }
                  }
                }

                function findClickableByRegex(regex, excludeRegex) {
                  const primary = [...document.querySelectorAll('button, a, div[role="button"], span[role="button"], [role="link"], div[tabindex="0"], span[tabindex="0"], label')];
                  let matches = primary.filter(el => {
                    if (!isVisible(el) || isDisabled(el)) return false;
                    const txt = getBtnText(el);
                    if (!txt || txt.length > 60) return false;
                    if (excludeRegex && excludeRegex.test(txt)) return false;
                    return regex.test(txt);
                  });
                  if (matches.length === 0) {
                    const fallback = [...document.querySelectorAll('span, div')];
                    matches = fallback.filter(el => {
                      if (!isVisible(el) || isDisabled(el)) return false;
                      if (el.children && el.children.length > 2) return false;
                      const txt = getBtnText(el);
                      if (!txt || txt.length > 40) return false;
                      if (excludeRegex && excludeRegex.test(txt)) return false;
                      return regex.test(txt);
                    });
                  }
                  if (matches.length === 0) return null;
                  // Prefer actual <button> or role="button" with smallest text length
                  matches.sort((a, b) => {
                    const aBtn = a.tagName === 'BUTTON' || a.getAttribute('role') === 'button' || a.tagName === 'A' ? 0 : 1;
                    const bBtn = b.tagName === 'BUTTON' || b.getAttribute('role') === 'button' || b.tagName === 'A' ? 0 : 1;
                    if (aBtn !== bBtn) return aBtn - bBtn;
                    return getBtnText(a).length - getBtnText(b).length;
                  });
                  return matches[0];
                }

                function describeInputContext(input) {
                  const parts = [
                    input.getAttribute('aria-label') || '',
                    input.getAttribute('placeholder') || '',
                    input.getAttribute('name') || '',
                    input.getAttribute('autocomplete') || '',
                    input.getAttribute('type') || ''
                  ];
                  if (input.id) {
                    const lbl = document.querySelector('label[for="' + CSS.escape(input.id) + '"]');
                    if (lbl) parts.push(getBtnText(lbl));
                  }
                  const parentLbl = input.closest('label');
                  if (parentLbl) parts.push(getBtnText(parentLbl));
                  const container = input.closest('div')?.parentElement;
                  if (container) {
                    const sibTexts = [...container.querySelectorAll('label, span, div')].slice(0, 6).map(x => getBtnText(x)).filter(t => t.length < 40);
                    parts.push(sibTexts.join(' '));
                  }
                  return parts.join(' ').toLowerCase();
                }

                function visibleInputs() {
                  return [...document.querySelectorAll('input:not([type="hidden"]):not([type="checkbox"]):not([type="radio"])')]
                    .filter(isVisible);
                }

                function visibleSelects() {
                  return [...document.querySelectorAll('select')].filter(isVisible);
                }

                function findInputMatching(matcherFn) {
                  return visibleInputs().find(inp => matcherFn(describeInputContext(inp), inp)) || null;
                }

                function selectDropdownOption(selectEl, matchFn) {
                  if (!selectEl) return false;
                  const opts = [...selectEl.options];
                  const target = opts.find((opt, idx) => !opt.disabled && idx > 0 && matchFn(opt)) ||
                    opts.find(opt => !opt.disabled && opt.value && matchFn(opt));
                  if (!target) return false;
                  if (selectEl.value === target.value) return true;
                  return setReactValue(selectEl, target.value);
                }

                function extractQrPayloadFromDom() {
                  try {
                    const canvases = [...document.querySelectorAll('canvas')].filter(isVisible);
                    for (const c of canvases) {
                      const r = c.getBoundingClientRect();
                      if (r.width >= 60 && r.height >= 60 && Math.abs(r.width - r.height) < 40) {
                        try {
                          const url = c.toDataURL('image/png');
                          if (url && url.startsWith('data:image')) return url;
                        } catch (_) {}
                        const iw = window.innerWidth || document.documentElement.clientWidth || 390;
                        return 'VIEW_RECT:' + [r.left, r.top, r.width, r.height, iw].join(',');
                      }
                    }

                    const imgs = [...document.querySelectorAll('img')].filter(isVisible);
                    for (const img of imgs) {
                      const r = img.getBoundingClientRect();
                      if (r.width >= 60 && r.height >= 60 && Math.abs(r.width - r.height) < 40) {
                        const src = img.getAttribute('src') || '';
                        if (src.startsWith('data:image')) {
                          return src;
                        }
                        try {
                          const tmp = document.createElement('canvas');
                          tmp.width = img.naturalWidth || Math.round(r.width * (window.devicePixelRatio || 1));
                          tmp.height = img.naturalHeight || Math.round(r.height * (window.devicePixelRatio || 1));
                          const ctx = tmp.getContext('2d');
                          ctx.fillStyle = '#FFFFFF';
                          ctx.fillRect(0, 0, tmp.width, tmp.height);
                          ctx.drawImage(img, 0, 0, tmp.width, tmp.height);
                          const dataUrl = tmp.toDataURL('image/png');
                          if (dataUrl && dataUrl.startsWith('data:image')) return dataUrl;
                        } catch (_) {}
                        const iw = window.innerWidth || document.documentElement.clientWidth || 390;
                        return 'VIEW_RECT:' + [r.left, r.top, r.width, r.height, iw].join(',');
                      }
                    }

                    const svgs = [...document.querySelectorAll('svg')].filter(isVisible);
                    for (const svg of svgs) {
                      const r = svg.getBoundingClientRect();
                      if (r.width >= 75 && r.height >= 75 && Math.abs(r.width - r.height) < 35) {
                        const iw = window.innerWidth || document.documentElement.clientWidth || 390;
                        return 'VIEW_RECT:' + [r.left, r.top, r.width, r.height, iw].join(',');
                      }
                    }
                  } catch (_) {}
                  return '';
                }

                let stepRunning = false;
                window.__blastXRunAutoStep = function() {
                  if (!window.__blastXAutoEnabled || stepRunning) return;
                  stepRunning = true;
                  try {
                    const st = readState();
                    if (!st || !st.xAutoEnabled || !st.xEmail) return;
                    const cid = typeof st.xCycleId === 'number' ? st.xCycleId : 0;
                    if (cid !== activeCycleId) {
                      resetCycleState(cid);
                    }

                    const now = Date.now();
                    const href = (window.location.href || '').toLowerCase();
                    const bodyText = (document.body ? (document.body.innerText || '') : '');
                    const lowText = bodyText.toLowerCase();

                    if (lowText.includes('something went wrong') && lowText.includes('try reloading')) {
                      const retryBtn = findClickableByRegex(/^retry$|^reload$/i);
                      if (retryBtn) dispatchFullTap(retryBtn);
                      return;
                    }

                    const isLoginVerificationUrl = href.includes('login_verification');
                    const is2faEnrollment = href.includes('two-factor') ||
                      href.includes('enrollment') ||
                      lowText.includes("verify it's you") ||
                      lowText.includes('verify it’s you') ||
                      lowText.includes('link the app to your x account') ||
                      lowText.includes('two-factor authentication');

                    // 1. Two-Factor Enrollment Flow & Settings
                    if (isLoginVerificationUrl || is2faEnrollment) {
                      // 1a. Final "Done" screen ("You're all set")
                      if (st.x2faKey && (lowText.includes("all set") || lowText.includes("you're all set") || lowText.includes("backup code"))) {
                        const doneBtn = findClickableByRegex(/^done$|^got it$/i);
                        if (doneBtn && now - doneClickedAt > 1800) {
                          doneClickedAt = now;
                          dispatchFullTap(doneBtn);
                          if (!completedReported) {
                            completedReported = true;
                            setTimeout(() => {
                              try {
                                if (window.BlastAutoBridge && typeof window.BlastAutoBridge.onX2faDoneAndCaptureCookies === 'function') {
                                  window.BlastAutoBridge.onX2faDoneAndCaptureCookies();
                                }
                              } catch (_) {}
                            }, 900);
                          }
                          return;
                        }
                      }

                      // 1b. QR code or Manual Key screen ("Link the app to your X account" / "Can't scan the QR code?" / "Enter this key")
                      const isQrOrManualKeyScreen =
                        lowText.includes('link the app') ||
                        lowText.includes('scan the qr') ||
                        lowText.includes('enter this key') ||
                        lowText.includes('secret key') ||
                        (!isLoginVerificationUrl && cantScanClickedAt > 0 && !st.x2faKey);
                      if (isQrOrManualKeyScreen) {
                        if (st.x2faKey) {
                          const nextBtn = findClickableByRegex(/^next$|^continue$/i);
                          if (nextBtn && now - qrNextClickedAt > 1600) {
                            qrNextClickedAt = now;
                            dispatchFullTap(nextBtn);
                          }
                          return;
                        }
                        if (now - qrCaptureAttemptAt > 1200) {
                          qrCaptureAttemptAt = now;
                          const qrPayload = extractQrPayloadFromDom();
                          if (qrPayload && window.BlastAutoBridge && typeof window.BlastAutoBridge.decodeXQrAndGenerateTotp === 'function') {
                            const ok = window.BlastAutoBridge.decodeXQrAndGenerateTotp(qrPayload);
                            if (ok) {
                              setTimeout(() => { window.__blastXRunAutoStep(); }, 350);
                              return;
                            }
                          }
                          // Manual key fallback if visible or via "Can't scan the QR code?"
                          const b32Match = bodyText.match(/\b([A-Z2-7]{4}(?:\s+[A-Z2-7]{4}){3,7}|[A-Z2-7]{16,32})\b/);
                          if (b32Match && window.BlastAutoBridge && typeof window.BlastAutoBridge.saveManualX2faKeyAndGenerateTotp === 'function') {
                            if (window.BlastAutoBridge.saveManualX2faKeyAndGenerateTotp(b32Match[1])) {
                              setTimeout(() => { window.__blastXRunAutoStep(); }, 350);
                              return;
                            }
                          }
                          const cantScanBtn = findClickableByRegex(/can['’]?t scan|enter key/i);
                          if (cantScanBtn && now - cantScanClickedAt > 2500) {
                            cantScanClickedAt = now;
                            dispatchFullTap(cantScanBtn);
                          }
                        }
                        return;
                      }

                      // 1c. TOTP 6-digit confirmation screen (after x2faKey captured)
                      if (st.x2faKey && !isLoginVerificationUrl) {
                        const codeInput = findInputMatching((ctx, inp) =>
                          inp.type === 'text' || inp.type === 'tel' || inp.type === 'number' || ctx.includes('code')
                        );
                        if (codeInput) {
                          const curVal = (codeInput.value || '').trim();
                          if ((!/^[0-9]{6}$/.test(curVal) || now - totpSubmittedAt > 30000) && now - totpSubmittedAt > 2500) {
                            const freshTotp = (window.BlastAutoBridge && typeof window.BlastAutoBridge.getFreshXTotpCode === 'function')
                              ? window.BlastAutoBridge.getFreshXTotpCode()
                              : '';
                            if (/^[0-9]{6}$/.test(freshTotp)) {
                              totpSubmittedAt = now;
                              setReactValue(codeInput, freshTotp);
                              setTimeout(() => {
                                const confirmBtn = findClickableByRegex(/^confirm$|^next$|^verify$/i);
                                if (confirmBtn) dispatchFullTap(confirmBtn);
                              }, 450);
                            }
                            return;
                          }
                          const confirmBtn = findClickableByRegex(/^confirm$|^next$|^verify$/i);
                          if (confirmBtn && /^[0-9]{6}$/.test(curVal) && now - totpSubmittedAt > 1200) {
                            totpSubmittedAt = now;
                            dispatchFullTap(confirmBtn);
                          }
                          return;
                        }
                      }

                      // 1d. "Verify it's you" -> click "Send code"
                      if (lowText.includes("verify it's you") || lowText.includes("verify it’s you")) {
                        const sendCodeBtn = findClickableByRegex(/^send\s*code$/i);
                        if (sendCodeBtn && now - sendCodeClickedAt > 2500) {
                          sendCodeClickedAt = now;
                          dispatchFullTap(sendCodeBtn);
                        }
                        return;
                      }

                      // 1e. 2FA Email OTP input (before QR / x2faKey)
                      if (!isLoginVerificationUrl && !st.x2faKey) {
                        const otpInput = findInputMatching((ctx, inp) =>
                          ctx.includes('code') || ctx.includes('otp') || inp.type === 'tel' || inp.type === 'number' || inp.type === 'text'
                        );
                        if (otpInput) {
                          const errorMatch = bodyText.match(/(?:incorrect|wrong|invalid|expired|didn'?t match|doesn'?t match|try again|failed|error|code you entered|please check)[^\n]{0,80}/i);
                          const errSnippet = errorMatch ? errorMatch[0].trim() : '';

                          if (errSnippet && errSnippet !== twoFaLastErrorText && st.xLastFilled2faOtp && now - twoFaOtpReqAt > 3000) {
                            twoFaLastErrorText = errSnippet;
                            setReactValue(otpInput, '');
                            twoFaOtpReqAt = now;
                            if (window.BlastAutoBridge && typeof window.BlastAutoBridge.requestX2faOtp === 'function') {
                              window.BlastAutoBridge.requestX2faOtp(true);
                            }
                            return;
                          }

                          if (/^[0-9]{6}$/.test(st.x2faOtp || '') && st.x2faOtp !== st.xLastFilled2faOtp) {
                            twoFaOtpFilledAt = now;
                            setReactValue(otpInput, st.x2faOtp);
                            if (window.BlastAutoBridge && typeof window.BlastAutoBridge.markX2faOtpFilled === 'function') {
                              window.BlastAutoBridge.markX2faOtpFilled(st.x2faOtp);
                            }
                            setTimeout(() => {
                              const nextBtn = findClickableByRegex(/^next$|^continue$|^confirm$|^verify$|^submit$/i);
                              if (nextBtn) dispatchFullTap(nextBtn);
                            }, 500);
                            return;
                          }

                          // If already filled a 2FA code > 7s ago and still stuck on this page, request a fresh retry code
                          if (st.xLastFilled2faOtp && twoFaOtpFilledAt > 0 && now - twoFaOtpFilledAt > 7000 && now - twoFaOtpReqAt > 5000 && st.xPhase !== 'NEED_X_2FA_OTP') {
                            setReactValue(otpInput, '');
                            twoFaOtpReqAt = now;
                            if (window.BlastAutoBridge && typeof window.BlastAutoBridge.requestX2faOtp === 'function') {
                              window.BlastAutoBridge.requestX2faOtp(true);
                            }
                            return;
                          }

                          if (!st.xLastFilled2faOtp && st.xPhase !== 'NEED_X_2FA_OTP' && now - twoFaOtpReqAt > 3500) {
                            twoFaOtpReqAt = now;
                            if (window.BlastAutoBridge && typeof window.BlastAutoBridge.requestX2faOtp === 'function') {
                              window.BlastAutoBridge.requestX2faOtp(false);
                            }
                          }
                          return;
                        }
                      }

                      // 1f. "Two-factor authentication" -> click Authentication app checkbox
                      if (isLoginVerificationUrl) {
                        const checkbox = [...document.querySelectorAll('input[type="checkbox"], [role="checkbox"], [role="switch"]')]
                          .find(el => {
                            if (!isVisible(el)) return false;
                            let cur = el.parentElement;
                            for (let depth = 0; depth < 4 && cur; depth++) {
                              const txt = (cur.innerText || cur.textContent || '').toLowerCase();
                              const hasAuth = txt.includes('authentication app') || txt.includes('authenticator app');
                              const hasOtherOption = txt.includes('text message') || txt.includes('security key');
                              if (hasAuth && !hasOtherOption) return true;
                              cur = cur.parentElement;
                            }
                            return false;
                          });
                        if (checkbox) {
                          const isChecked = checkbox.checked === true || checkbox.getAttribute('aria-checked') === 'true';
                          if (isChecked && st.x2faKey && !completedReported) {
                            completedReported = true;
                            if (window.BlastAutoBridge && typeof window.BlastAutoBridge.onX2faDoneAndCaptureCookies === 'function') {
                              window.BlastAutoBridge.onX2faDoneAndCaptureCookies();
                            }
                            return;
                          }
                          if (!isChecked && now - authAppClickedAt > 2500) {
                            authAppClickedAt = now;
                            dispatchFullTap(checkbox);
                            return;
                          }
                        } else {
                          const authRow = findClickableByRegex(/authentication\s*app|authenticator\s*app/i, /text\s*message|security\s*key/i);
                          if (authRow && now - authAppClickedAt > 2500) {
                            authAppClickedAt = now;
                            dispatchFullTap(authRow);
                            return;
                          }
                        }
                      }
                      return;
                    }

                    // 2. X Onboarding Screens (/i/jf/onboard or x.com/login)

                    // 2a. Birthday screen ("When's your birthday?")
                    const selects = visibleSelects();
                    if (selects.length >= 3 || lowText.includes("when's your birthday") || lowText.includes("when’s your birthday")) {
                      if (selects.length >= 3 && pickedDob) {
                        let monthSel = null, daySel = null, yearSel = null;
                        selects.forEach(s => {
                          const ctx = describeInputContext(s);
                          if (ctx.includes('month')) monthSel = s;
                          else if (ctx.includes('day')) daySel = s;
                          else if (ctx.includes('year')) yearSel = s;
                        });
                        if (!monthSel || !daySel || !yearSel) {
                          monthSel = selects[0];
                          daySel = selects[1];
                          yearSel = selects[2];
                        }
                        const monthName = MONTHS[pickedDob.month - 1].toLowerCase();
                        selectDropdownOption(monthSel, opt => {
                          const t = (opt.textContent || '').trim().toLowerCase();
                          const v = (opt.value || '').trim();
                          return t.startsWith(monthName.slice(0, 3)) || v === String(pickedDob.month) || v === String(pickedDob.month).padStart(2, '0');
                        });
                        selectDropdownOption(daySel, opt => {
                          const t = (opt.textContent || '').trim();
                          const v = (opt.value || '').trim();
                          return t === String(pickedDob.day) || v === String(pickedDob.day) || v === String(pickedDob.day).padStart(2, '0');
                        });
                        selectDropdownOption(yearSel, opt => {
                          const t = (opt.textContent || '').trim();
                          const v = (opt.value || '').trim();
                          return t === String(pickedDob.year) || v === String(pickedDob.year);
                        });
                        const contBtn = findClickableByRegex(/^continue$|^next$/i);
                        if (contBtn && now - dobSubmittedAt > 1800) {
                          dobSubmittedAt = now;
                          dispatchFullTap(contBtn);
                        }
                      }
                      return;
                    }

                    // 2b. "Set up your account" (Name, Username, Password)
                    const pwdInput = findInputMatching((ctx, inp) => inp.type === 'password' || ctx.includes('password'));
                    const userInput = findInputMatching((ctx, inp) => ctx.includes('username') && !ctx.includes('email'));
                    const nameInput = findInputMatching((ctx, inp) =>
                      (ctx.includes('full name') || (ctx.includes('name') && !ctx.includes('username') && !ctx.includes('email'))) &&
                      inp.type !== 'password'
                    );
                    if (lowText.includes('set up your account') || (pwdInput && (userInput || nameInput))) {
                      if (nameInput && (nameInput.value || '').trim() !== pickedFullName) {
                        setReactValue(nameInput, pickedFullName);
                      }
                      if (userInput && st.xUsername && (userInput.value || '').trim().replace(/^@/, '') !== st.xUsername) {
                        setReactValue(userInput, st.xUsername);
                      }
                      if (pwdInput && st.xPassword && (pwdInput.value || '') !== st.xPassword) {
                        setReactValue(pwdInput, st.xPassword);
                      }
                      const nameReady = !nameInput || (nameInput.value || '').trim().length >= 2;
                      const userReady = !userInput || !st.xUsername || (userInput.value || '').trim().replace(/^@/, '') === st.xUsername;
                      const pwdReady = !pwdInput || !st.xPassword || (pwdInput.value || '') === st.xPassword;
                      const contBtn = findClickableByRegex(/^continue$|^next$|^sign up$/i);
                      if (contBtn && nameReady && userReady && pwdReady && now - accountFilledAt > 1800) {
                        accountFilledAt = now;
                        setTimeout(() => {
                          const b = findClickableByRegex(/^continue$|^next$|^sign up$/i);
                          if (b) dispatchFullTap(b);
                        }, 300);
                      }
                      return;
                    }

                    // 2c. "Privacy preferences"
                    if (lowText.includes('privacy preferences') || lowText.includes('customize your experience')) {
                      const contBtn = findClickableByRegex(/^continue$|^next$/i);
                      if (contBtn && now - privacyClickedAt > 1800) {
                        privacyClickedAt = now;
                        dispatchFullTap(contBtn);
                      }
                      return;
                    }

                    // 2d. Signup Email Verification Code ("We sent you a code")
                    const isSignupOtpScreen = lowText.includes('we sent you a code') ||
                      lowText.includes('enter it below to verify') ||
                      (lowText.includes('verification code') && !lowText.includes('email or username'));
                    if (isSignupOtpScreen) {
                      const codeInput = findInputMatching((ctx, inp) =>
                        ctx.includes('code') || ctx.includes('otp') || inp.type === 'tel' || inp.type === 'number' || inp.type === 'text'
                      );
                      if (codeInput) {
                        if (/^[0-9]{6}$/.test(st.xSignupOtp || '') && st.xSignupOtp !== st.xLastFilledSignupOtp) {
                          signupOtpFilledAt = now;
                          setReactValue(codeInput, st.xSignupOtp);
                          if (window.BlastAutoBridge && typeof window.BlastAutoBridge.markXSignupOtpFilled === 'function') {
                            window.BlastAutoBridge.markXSignupOtpFilled(st.xSignupOtp);
                          }
                          setTimeout(() => {
                            const nextBtn = findClickableByRegex(/^continue$|^next$|^verify$/i);
                            if (nextBtn) dispatchFullTap(nextBtn);
                          }, 1500);
                          return;
                        }
                        if (!st.xLastFilledSignupOtp && st.xPhase !== 'NEED_X_SIGNUP_OTP' && now - signupOtpReqAt > 3500) {
                          signupOtpReqAt = now;
                          if (window.BlastAutoBridge && typeof window.BlastAutoBridge.requestXSignupOtp === 'function') {
                            window.BlastAutoBridge.requestXSignupOtp();
                          }
                        }
                        return;
                      }
                    }

                    // 2e. "See what's happening" / Email input screen
                    const emailInput = findInputMatching((ctx, inp) =>
                      inp.type === 'email' ||
                      ctx.includes('email or username') ||
                      (ctx.includes('email') && !ctx.includes('code'))
                    );
                    if (emailInput && (lowText.includes("see what's happening") || lowText.includes("see what’s happening") || !lowText.includes('sign in to x'))) {
                      if ((emailInput.value || '').trim() !== st.xEmail && now - emailFilledAt > 1200) {
                        emailFilledAt = now;
                        setReactValue(emailInput, st.xEmail);
                      }
                      const contBtn = findClickableByRegex(/^continue$|^next$/i);
                      if (contBtn && (emailInput.value || '').trim() === st.xEmail && now - emailFilledAt > 350) {
                        emailFilledAt = now + 1500;
                        dispatchFullTap(contBtn);
                      }
                      return;
                    }

                    // 2f. If landed on "Sign in to X" first, click "Sign up" or "Create account"
                    if ((lowText.includes('sign in to x') || lowText.includes('happening now')) && !emailInput && !pwdInput) {
                      const signUpLink = findClickableByRegex(/^sign\s*up$|^create\s*account$/i);
                      if (signUpLink && now - lastCreateAccClickAt > 2500) {
                        lastCreateAccClickAt = now;
                        dispatchFullTap(signUpLink);
                        return;
                      }
                    }

                    // 3. Post-onboarding redirect in SAME TAB to https://x.com/settings/account/login_verification
                    const stillOnOnboardingPrompt =
                      lowText.includes('privacy preferences') ||
                      lowText.includes('customize your experience') ||
                      lowText.includes('set up your account') ||
                      lowText.includes("when's your birthday") ||
                      lowText.includes('when’s your birthday') ||
                      lowText.includes('we sent you a code');
                    const onHomeOrCompletedOnboarding =
                      !stillOnOnboardingPrompt && (
                        href.includes('/home') ||
                        (privacyClickedAt > 0 && now - privacyClickedAt > 1200) ||
                        (!href.includes('onboard') && !href.includes('login') && accountFilledAt > 0 && now - accountFilledAt > 3500)
                      );
                    if (onHomeOrCompletedOnboarding && !isLoginVerificationUrl && now - loginVerificationNavAt > 4000) {
                      loginVerificationNavAt = now;
                      window.location.href = 'https://x.com/settings/account/login_verification';
                    }
                  } finally {
                    stepRunning = false;
                  }
                };

                if (!window.__blastXObserverInstalled) {
                  window.__blastXObserverInstalled = true;
                  try {
                    const obs = new MutationObserver(() => {
                      if (window.__blastXAutoEnabled && typeof window.__blastXRunAutoStep === 'function') {
                        window.__blastXRunAutoStep();
                      }
                    });
                    if (document.documentElement) {
                      obs.observe(document.documentElement, { childList: true, subtree: true, attributes: true });
                    }
                  } catch (_) {}
                  setInterval(() => {
                    if (window.__blastXAutoEnabled && typeof window.__blastXRunAutoStep === 'function') {
                      window.__blastXRunAutoStep();
                    }
                  }, 550);
                }

                if (window.__blastXAutoEnabled) {
                  setTimeout(() => { window.__blastXRunAutoStep(); }, 350);
                }
              } catch (_) {}
            })();
        """.trimIndent()
    }
}
