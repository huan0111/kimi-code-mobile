(function () {
    // The main page and window.open popups use separate WebViews.
    // Neutralize the browser tap overlay, not the page's selected/active states.
    var parent = document.head || document.documentElement;
    if (!parent || document.getElementById("ka01-press-feedback")) return;
    var style = document.createElement("style");
    style.id = "ka01-press-feedback";
    style.textContent = `
:root, :root * {
  -webkit-tap-highlight-color: rgba(128, 128, 128, .16) !important;
}
/* A long press can select a button label after the tap overlay fades.
   Keep prose, links, text fields and editors selectable. */
button:not([contenteditable]), [role="button"]:not([contenteditable]),
[role="tab"]:not([contenteditable]), [role="switch"]:not([contenteditable]),
[role="menuitem"]:not([contenteditable]), [role="radio"]:not([contenteditable]),
[role="checkbox"]:not([contenteditable]), [role="option"]:not([contenteditable]),
.ui-seg__item, .mgh, .mshow-more, .rc-dev-trigger {
  -webkit-user-select: none;
  user-select: none;
}
`;
    parent.appendChild(style);
})()
