(function () {
    if (window.__ka01ProjectNavigation) {
        return;
    }

    var current = null;
    var notifiedOpen = null;
    var scheduled = false;
    var saved = { scrollTop: 0, expanded: {}, returnToNavigator: false };
    var PROJECT_LABELS = ["项目", "Projects", "按项目", "Group by project", "By project"];
    var SEARCH_LABELS = ["搜索会话或项目", "Search sessions or projects"];
    var NEW_SESSION_LABELS = ["新建会话", "New Session", "New session"];
    var NEW_PROJECT_LABELS = ["新建项目", "New Project", "New project"];
    var OPEN_LABELS = ["切换会话 / 项目", "Switch session / project"];
    var SETTINGS_LABELS = ["会话设置", "Session settings", "Session Settings"];

    var style = document.createElement("style");
    style.id = "ka01-project-navigation-style";
    style.textContent = `
@media (max-width: 640px) {
  [data-ka01-nav-overlay] {
    inset: 0 !important;
    width: 100% !important;
    height: 100% !important;
    max-height: none !important;
    align-items: stretch !important;
    justify-content: stretch !important;
    padding: 0 !important;
    background: var(--color-bg, #fff) !important;
    opacity: 1 !important;
    transition: none !important;
    animation: none !important;
  }
  [data-ka01-project-nav] {
    box-sizing: border-box !important;
    width: 100% !important;
    max-width: none !important;
    height: 100% !important;
    min-height: 100% !important;
    max-height: none !important;
    margin: 0 !important;
    border: 0 !important;
    border-radius: 0 !important;
    box-shadow: none !important;
    padding: 0 !important;
    background: var(--color-bg, #fff) !important;
    opacity: 1 !important;
    transition: none !important;
    transform: none !important;
    animation: none !important;
    overflow: hidden !important;
  }
  [data-ka01-project-nav] > .drawer-handle,
  [data-ka01-project-nav] > .drag-handle,
  [data-ka01-project-nav] > .sheet-handle,
  [data-ka01-project-nav] > .ui-dialog__handle,
  [data-ka01-project-nav] > .sheet-grab {
    display: none !important;
  }
  [data-ka01-nav-overlay] > .sheet-scrim {
    display: none !important;
  }
  [data-ka01-project-topbar] {
    flex: none !important;
    box-sizing: border-box !important;
    display: flex !important;
    align-items: center !important;
    width: 100% !important;
    height: 50px !important;
    padding: 0 12px !important;
    border-bottom: var(--p-hairline, .5px) solid var(--color-line) !important;
    background: var(--color-surface) !important;
    color: var(--color-text) !important;
    font-family: var(--font-ui) !important;
    user-select: none !important;
  }
  [data-ka01-project-topbar] > button {
    flex: none !important;
    display: inline-flex !important;
    align-items: center !important;
    justify-content: center !important;
    width: 44px !important;
    height: 44px !important;
    padding: 0 !important;
    border: 0 !important;
    border-radius: 10px !important;
    background: transparent !important;
    color: var(--color-text) !important;
    -webkit-tap-highlight-color: transparent !important;
  }
  [data-ka01-project-topbar] > button:active {
    background: var(--color-selected) !important;
  }
  [data-ka01-project-topbar] > button:focus-visible {
    outline: none !important;
    box-shadow: var(--p-focus-ring) !important;
  }
  [data-ka01-project-topbar] > button svg {
    width: 22px !important;
    height: 22px !important;
  }
  [data-ka01-project-title] {
    flex: 1 1 auto !important;
    min-width: 0 !important;
    overflow: hidden !important;
    text-overflow: ellipsis !important;
    text-align: center !important;
    white-space: nowrap !important;
    font-size: 16px !important;
    font-weight: 400 !important;
  }
  [data-ka01-project-nav] .ui-dialog__head {
    flex: 0 0 auto !important;
    min-height: 56px !important;
    box-sizing: border-box !important;
    align-items: center !important;
    padding: 10px 16px !important;
    border-bottom: 1px solid var(--color-subtle, rgba(0,0,0,.06)) !important;
  }
  [data-ka01-project-nav] .ui-dialog__body,
  [data-ka01-project-nav] .sheet-body {
    flex: 1 1 auto !important;
    min-height: 0 !important;
    box-sizing: border-box !important;
    overflow-x: hidden !important;
    overflow-y: auto !important;
    overscroll-behavior: contain !important;
    -webkit-overflow-scrolling: touch !important;
    padding: 8px 16px calc(88px + env(safe-area-inset-bottom, 0px)) !important;
    scroll-padding-bottom: calc(88px + env(safe-area-inset-bottom, 0px)) !important;
  }
  [data-ka01-project-nav] [data-ka01-project-tabs] {
    display: none !important;
  }
  [data-ka01-recent] {
    margin: 20px 0 0;
    color: var(--color-text);
    font-family: var(--markdown-font-family, var(--font-ui, sans-serif));
    font-size: var(--markdown-body-font-size, 14px);
  }
  [data-ka01-recent] > strong {
    display: block; padding: 0 8px 6px; font-weight: 600;
  }
  [data-ka01-recent] > button {
    display: flex; align-items: center; width: 100%; min-height: 48px;
    background: transparent; border: 0; border-radius: 8px; padding: 0 8px;
    color: inherit; font: inherit; font-weight: 400; text-align: left;
    -webkit-tap-highlight-color: transparent; user-select: none;
  }
  [data-ka01-recent] > button:active { background: var(--color-selected,rgba(0,0,0,.05)) !important; }
  [data-ka01-recent] > button[aria-current="true"] { color: var(--color-accent); }
  [data-ka01-recent] > button > span {
    overflow: hidden; white-space: nowrap; text-overflow: ellipsis;
  }
  [data-ka01-project-nav] .ka01-project-row {
    min-height: 52px !important;
    margin-top: 8px !important;
    padding-top: 8px !important;
    border-top: 1px solid var(--color-subtle, rgba(0,0,0,.06)) !important;
    font-weight: 600 !important;
  }
  /* The actions section already draws the first divider. Keep the row geometry. */
  [data-ka01-project-nav] .actions ~ .mlist > .mgroup.ka01-project-row:first-child {
    border-top-color: transparent !important;
  }
  [data-ka01-project-nav] .ka01-project-row .mgh-name {
    color: var(--color-text) !important;
  }
  [data-ka01-project-nav] .ka01-project-row .mgh-name,
  [data-ka01-project-nav] .ka01-session-row .t,
  [data-ka01-project-nav] .srow .t {
    font-family: var(--markdown-font-family, var(--font-ui, sans-serif)) !important;
    font-size: var(--markdown-body-font-size, 14px) !important;
    font-weight: var(--markdown-font-weight-regular, 400) !important;
    line-height: var(--markdown-body-line-height, 22px) !important;
  }
  [data-ka01-project-nav] .ka01-project-row .mgh-folder {
    color: var(--color-text-muted) !important;
  }
  [data-ka01-project-nav] .ka01-project-row .mgh-path {
    color: var(--color-text-faint) !important;
  }
  [data-ka01-project-nav] .ka01-session-row {
    box-sizing: border-box !important;
    width: calc(100% - 20px) !important;
    max-width: calc(100% - 20px) !important;
    min-height: 48px !important;
    margin-left: 20px !important;
    padding-left: 14px !important;
    font-weight: 400 !important;
    background: transparent !important;
    border-color: transparent !important;
    box-shadow: none !important;
  }
  [data-ka01-project-nav] .ka01-session-row,
  [data-ka01-project-nav] .ka01-session-row * {
    -webkit-tap-highlight-color: transparent !important;
  }
  [data-ka01-project-nav] .ka01-session-row .t {
    color: var(--color-text) !important;
  }
  [data-ka01-project-nav] .ka01-session-row.cur .t {
    color: var(--color-accent) !important;
  }
  [data-ka01-project-nav] .ka01-session-row .time {
    color: var(--color-text-faint) !important;
  }
  [data-ka01-project-nav] .ka01-session-row:hover {
    background: transparent !important;
    box-shadow: none !important;
  }
  [data-ka01-project-nav] .ka01-session-row:active {
    background: transparent !important;
    box-shadow: none !important;
  }
  [data-ka01-project-nav] .ka01-session-row[data-ka01-session-pressed="true"] {
    background: var(--color-selected, rgba(0,0,0,.05)) !important;
    box-shadow: none !important;
  }
  [data-ka01-project-nav] .ka01-session-row:focus:not(:focus-visible) {
    outline: none !important;
    box-shadow: none !important;
  }
  [data-ka01-project-nav] .ka01-session-row:focus-visible {
    box-shadow: var(--p-focus-ring) !important;
  }
  [data-ka01-project-nav] .srow,
  [data-ka01-project-nav] .srow * {
    -webkit-tap-highlight-color: transparent !important;
  }
  [data-ka01-project-nav] .srow {
    background: transparent !important;
    border-color: transparent !important;
    box-shadow: none !important;
  }
  [data-ka01-project-nav] .srow .t {
    color: var(--color-text) !important;
  }
  [data-ka01-project-nav] .srow.cur .t {
    color: var(--color-accent) !important;
  }
  [data-ka01-project-nav] .srow .time {
    color: var(--color-text-faint) !important;
  }
  [data-ka01-project-nav] .srow:hover,
  [data-ka01-project-nav] .srow:active {
    background: transparent !important;
    box-shadow: none !important;
  }
  [data-ka01-project-nav] .srow[data-ka01-session-pressed="true"] {
    background: var(--color-selected, rgba(0,0,0,.05)) !important;
    box-shadow: none !important;
  }
  [data-ka01-project-nav] .srow:focus:not(:focus-visible) {
    outline: none !important;
    box-shadow: none !important;
  }
  [data-ka01-project-nav] .srow:focus-visible {
    box-shadow: var(--p-focus-ring) !important;
  }
  [data-ka01-project-nav] .actions .newrow:not(.secondary) {
    color: var(--color-text) !important;
  }
  [data-ka01-project-nav] .actions .newrow.secondary {
    color: var(--color-text-muted) !important;
  }
  [data-ka01-project-nav] .ka01-session-row:last-child {
    margin-bottom: 16px !important;
  }
  [data-ka01-project-nav] .ka01-session-running {
    position: relative !important;
  }
  [data-ka01-project-nav] .ka01-session-running::after {
    content: "";
    flex: 0 0 auto;
    width: 15px;
    height: 15px;
    margin-left: auto;
    align-self: center;
    box-sizing: border-box;
    border: 2px solid var(--color-subtle, rgba(0,0,0,.12));
    border-top-color: var(--color-accent, #1a88ff);
    border-radius: 50%;
    animation: ka01-nav-spin .8s linear infinite;
  }
  [data-ka01-project-nav] [data-ka01-unclassified] {
    margin-top: 16px !important;
    opacity: .78;
  }
  [data-ka01-conversation-topbar] > [data-ka01-conversation-back] {
    flex: none !important;
    width: 44px !important;
    height: 44px !important;
    margin-left: 0 !important;
    padding: 0 !important;
    display: inline-flex !important;
    align-items: center !important;
    justify-content: center !important;
    border: 0 !important;
    border-radius: 10px !important;
    background: transparent !important;
    color: var(--color-text) !important;
  }
  [data-ka01-conversation-topbar] > [data-ka01-conversation-back],
  [data-ka01-conversation-topbar] > [data-ka01-conversation-back] * {
    -webkit-tap-highlight-color: transparent !important;
  }
  [data-ka01-conversation-topbar] > [data-ka01-conversation-back]:active {
    background: transparent !important;
  }
  [data-ka01-conversation-topbar] > [data-ka01-conversation-back][data-ka01-conversation-pressed="true"] {
    background: var(--color-selected, rgba(0,0,0,.05)) !important;
  }
  [data-ka01-conversation-topbar] > [data-ka01-conversation-back]:focus:not(:focus-visible) {
    outline: none !important;
    box-shadow: none !important;
  }
  [data-ka01-conversation-topbar] > [data-ka01-conversation-back]:focus-visible {
    outline: none !important;
    box-shadow: var(--p-focus-ring) !important;
  }
  [data-ka01-conversation-topbar] > [data-ka01-conversation-back] svg {
    width: 22px !important;
    height: 22px !important;
  }
  [data-ka01-conversation-topbar] > .tb-main {
    gap: 0 !important;
    margin-right: 0 !important;
    padding: 0 !important;
    pointer-events: none !important;
  }
  [data-ka01-conversation-topbar] > .tb-main .st {
    display: none !important;
  }
  [data-ka01-conversation-topbar] > .tb-main .tb-line {
    align-items: center !important;
  }
  [data-ka01-conversation-topbar] > .tb-main .dir,
  [data-ka01-conversation-topbar] > .tb-main .sl,
  [data-ka01-conversation-topbar] > .tb-main .cv {
    display: none !important;
  }
  [data-ka01-conversation-topbar] > .tb-main .tt {
    flex: 1 1 auto !important;
    min-width: 0 !important;
    overflow: hidden !important;
    text-overflow: ellipsis !important;
    text-align: center !important;
    white-space: nowrap !important;
    font-weight: 400 !important;
  }
  .u-turn .u-bub.turn-anchor .u-text {
    font-family: var(--markdown-font-family, var(--font-ui, sans-serif)) !important;
    font-size: var(--markdown-body-font-size, 14px) !important;
    font-weight: var(--markdown-font-weight-regular, 400) !important;
    line-height: var(--markdown-body-line-height, 22px) !important;
  }
}
@keyframes ka01-nav-spin { to { transform: rotate(360deg); } }
`;
    (document.head || document.documentElement).appendChild(style);

    function visible(element) {
        return !!(element && element.isConnected && element.getClientRects().length > 0);
    }

    function text(element) {
        return element && (element.textContent || "").replace(/\s+/g, " ").trim();
    }

    function exact(element, labels) {
        var value = text(element);
        return labels.indexOf(value) >= 0;
    }

    function projectTab(dialog) {
        var controls = dialog.querySelectorAll('[role="tab"], button');
        for (var i = 0; i < controls.length; i++) {
            if (exact(controls[i], PROJECT_LABELS)) {
                return controls[i];
            }
        }
        return null;
    }

    function searchInput(dialog) {
        var inputs = dialog.querySelectorAll('input[type="search"], input[placeholder]');
        for (var i = 0; i < inputs.length; i++) {
            var placeholder = inputs[i].getAttribute("placeholder") || "";
            if (SEARCH_LABELS.indexOf(placeholder) >= 0) {
                return inputs[i];
            }
        }
        return null;
    }

    function projectRows(dialog) {
        return dialog.querySelectorAll('[data-workspace-id]:not([data-session-id]), [data-project-id]:not([data-session-id]), [data-testid*="workspace-row"], [data-testid*="project-row"], [class*="workspace-group"], [class*="project-group"], [class*="workspace-item"], [class*="project-item"], .mgroup');
    }

    function sessionRows(dialog) {
        return dialog.querySelectorAll('[data-session-id], [data-testid*="session-row"], [class*="session-row"], [class*="session-item"], .srow');
    }

    function hasAction(dialog, labels) {
        var controls = dialog.querySelectorAll('button, [role="button"]');
        for (var i = 0; i < controls.length; i++) {
            if (exact(controls[i], labels)) {
                return true;
            }
        }
        return false;
    }

    function findDialog() {
        var dialogs = document.querySelectorAll('.ui-dialog[role="dialog"], .sheet-panel[role="dialog"]');
        for (var i = dialogs.length - 1; i >= 0; i--) {
            var dialog = dialogs[i];
            if (!visible(dialog)) {
                continue;
            }
            var officialMobileSheet = dialog.classList.contains("sheet-panel")
                && dialog.querySelector(".actions .newrow")
                && dialog.querySelector(".view-tabs .ui-seg")
                && dialog.querySelector(".mlist");
            if (officialMobileSheet) {
                return dialog;
            }
            var grouped = projectTab(dialog);
            var projects = projectRows(dialog).length > 0;
            var realisticDrawer = grouped && projects
                && hasAction(dialog, NEW_SESSION_LABELS)
                && hasAction(dialog, NEW_PROJECT_LABELS);
            var legacySwitcher = searchInput(dialog) && (grouped || projects);
            if (realisticDrawer || legacySwitcher) {
                return dialog;
            }
        }
        return null;
    }

    function body(dialog) {
        return dialog.querySelector('.ui-dialog__body, .sheet-body') || dialog;
    }

    function rowKey(row, index) {
        if (row.classList.contains("mgroup")) {
            return "mgroup:" + text(row.querySelector(".mgh-name")) + "|" + text(row.querySelector(".mgh-path"));
        }
        return row.getAttribute("data-workspace-id") || row.getAttribute("data-project-id") || text(row).slice(0, 100) || String(index);
    }

    function expansionControl(row) {
        if (row.hasAttribute("aria-expanded")) {
            return row;
        }
        return row.querySelector('[aria-expanded]');
    }

    function saveState() {
        if (!current) {
            return;
        }
        saved.scrollTop = body(current).scrollTop;
        var rows = projectRows(current);
        for (var i = 0; i < rows.length; i++) {
            if (rows[i].classList.contains("mgroup")) {
                var officialContent = rows[i].querySelector(".mgh + div");
                saved.expanded[rowKey(rows[i], i)] = !!officialContent && officialContent.style.display !== "none";
                continue;
            }
            var control = expansionControl(rows[i]);
            var expanded = control ? control.getAttribute("aria-expanded") : null;
            if (expanded === "true" || expanded === "false") {
                saved.expanded[rowKey(rows[i], i)] = expanded === "true";
            }
        }
    }

    function restoreState() {
        var search = current ? searchInput(current) : null;
        if (!current || (search && search.value)) {
            return;
        }
        var rows = projectRows(current);
        for (var i = 0; i < rows.length; i++) {
            var wanted = saved.expanded[rowKey(rows[i], i)];
            if (typeof wanted !== "boolean") {
                continue;
            }
            if (rows[i].classList.contains("mgroup")) {
                var officialContent = rows[i].querySelector(".mgh + div");
                var officialExpanded = !!officialContent && officialContent.style.display !== "none";
                var officialControl = rows[i].querySelector(".mgh");
                if (officialExpanded !== wanted && officialControl) {
                    officialControl.click();
                }
                continue;
            }
            var control = expansionControl(rows[i]);
            var expanded = control && control.getAttribute("aria-expanded") === "true";
            if (expanded !== wanted && control) {
                control.click();
            }
        }
        body(current).scrollTop = saved.scrollTop;
    }

    function markRows(dialog) {
        var projects = projectRows(dialog);
        for (var i = 0; i < projects.length; i++) {
            if (!projects[i].classList.contains("ka01-project-row")) projects[i].classList.add("ka01-project-row");
            var workspace = projects[i].getAttribute("data-workspace-id") || projects[i].getAttribute("data-project-id");
            if (workspace === "unassigned" || workspace === "uncategorized") {
                projects[i].setAttribute("data-ka01-unclassified", "true");
                if (projects[i].parentNode) {
                    projects[i].parentNode.appendChild(projects[i]);
                }
                if (!projects[i].hasAttribute("data-ka01-unclassified-collapsed")) {
                    projects[i].setAttribute("data-ka01-unclassified-collapsed", "true");
                    var unclassifiedControl = projects[i].querySelector('[aria-expanded="true"]');
                    if (unclassifiedControl) {
                        unclassifiedControl.click();
                    }
                }
            }
        }
        var sessions = sessionRows(dialog);
        for (var j = 0; j < sessions.length; j++) {
            var row = sessions[j];
            if (!row.classList.contains("ka01-session-row")) row.classList.add("ka01-session-row");
            var running = row.querySelector('.kw-dot--running, [data-status="running"], [data-state="running"], [data-session-status="running"], .t.run');
            row.classList.toggle("ka01-session-running", !!running);
        }
    }

    function ensureProjectTopbar(dialog) {
        if (dialog.querySelector('[data-ka01-project-topbar]')) {
            return;
        }
        var bar = document.createElement("div");
        bar.setAttribute("data-ka01-project-topbar", "true");
        var back = document.createElement("button");
        back.type = "button";
        back.setAttribute("aria-label", "返回设备");
        back.innerHTML = '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="m15 18-6-6 6-6" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/></svg>';
        back.addEventListener("click", function (event) {
            event.preventDefault();
            event.stopPropagation();
            if (window.AndroidNavigation && window.AndroidNavigation.home) {
                window.AndroidNavigation.home();
            }
        });
        var title = document.createElement("span");
        title.setAttribute("data-ka01-project-title", "true");
        var label = "项目";
        try {
            if (window.AndroidNavigation && window.AndroidNavigation.projectTitle) {
                label = window.AndroidNavigation.projectTitle() || label;
            }
        } catch (e) {
        }
        title.textContent = label;
        var menu = document.createElement("button");
        menu.type = "button";
        menu.setAttribute("aria-label", "更多");
        menu.innerHTML = '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M12 5.2 m-1.6 0 a1.6 1.6 0 1 0 3.2 0 a1.6 1.6 0 1 0 -3.2 0 Z M12 12 m-1.6 0 a1.6 1.6 0 1 0 3.2 0 a1.6 1.6 0 1 0 -3.2 0 Z M12 18.8 m-1.6 0 a1.6 1.6 0 1 0 3.2 0 a1.6 1.6 0 1 0 -3.2 0 Z" fill="currentColor"/></svg>';
        menu.addEventListener("click", function (event) {
            event.preventDefault();
            event.stopPropagation();
            if (window.AndroidNavigation && window.AndroidNavigation.showMenu) {
                window.AndroidNavigation.showMenu();
            }
        });
        bar.appendChild(back);
        bar.appendChild(title);
        bar.appendChild(menu);
        dialog.insertBefore(bar, dialog.firstChild);
    }

    function notify(open) {
        if (notifiedOpen === open) {
            return;
        }
        notifiedOpen = open;
        try {
            if (window.AndroidNavigation) {
                window.AndroidNavigation.setOpen(open);
            }
        } catch (e) {
        }
    }

    function clearMarker() {
        clearPressed();
        if (!current) {
            return;
        }
        var projectTopbar = current.querySelector('[data-ka01-project-topbar]');
        if (projectTopbar) {
            projectTopbar.remove();
        }
        current.removeAttribute("data-ka01-project-nav");
        current.removeAttribute("data-ka01-restored");
        var overlay = current.closest('.ui-dialog__overlay, .sheet-root');
        if (overlay) {
            overlay.removeAttribute("data-ka01-nav-overlay");
        }
        current = null;
        notify(false);
    }

    function enhanceConversationTopbar() {
        var controls = document.querySelectorAll('.topbar > button.tb-main[aria-label]');
        for (var i = 0; i < controls.length; i++) {
            var main = controls[i];
            if (OPEN_LABELS.indexOf(main.getAttribute("aria-label") || "") < 0) {
                continue;
            }
            var line = main.querySelector('.tb-line');
            if (!line || !line.querySelector('.dir') || !line.querySelector('.tt') || !line.querySelector('.cv')) {
                continue;
            }
            var settings = main.nextElementSibling;
            if (!settings || settings.tagName !== "BUTTON"
                || SETTINGS_LABELS.indexOf(settings.getAttribute("aria-label") || "") < 0) {
                continue;
            }
            var topbar = main.parentElement;
            var firstEnhancement = !topbar.hasAttribute("data-ka01-conversation-topbar");
            topbar.setAttribute("data-ka01-conversation-topbar", "true");
            main.setAttribute("tabindex", "-1");
            main.setAttribute("aria-disabled", "true");
            if (topbar.querySelector('[data-ka01-conversation-back]')) {
                continue;
            }
            var back = document.createElement("button");
            back.type = "button";
            back.setAttribute("aria-label", "返回项目列表");
            back.setAttribute("data-ka01-conversation-back", "true");
            back.innerHTML = '<svg viewBox="0 0 24 24" aria-hidden="true" focusable="false"><path d="m15 18-6-6 6-6" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/></svg>';
            var backPointerId = null;
            function clearBackPointer(event) {
                if (!event || event.pointerId === backPointerId) {
                    backPointerId = null;
                    back.removeAttribute("data-ka01-conversation-pressed");
                }
            }
            back.addEventListener("pointerdown", function (event) {
                if (event.isPrimary === false || (event.pointerType === "mouse" && event.button !== 0)) {
                    return;
                }
                backPointerId = event.pointerId;
                back.setAttribute("data-ka01-conversation-pressed", "true");
            }, {passive: true});
            back.addEventListener("pointerup", clearBackPointer, {passive: true});
            back.addEventListener("pointercancel", clearBackPointer, {passive: true});
            back.addEventListener("lostpointercapture", clearBackPointer, {passive: true});
            back.addEventListener("pointerout", function (event) {
                if (event.pointerId === backPointerId
                    && (!event.relatedTarget || !back.contains(event.relatedTarget))) {
                    clearBackPointer(event);
                }
            }, {passive: true});
            back.addEventListener("click", function (event) {
                event.preventDefault();
                event.stopPropagation();
                if (openNavigator()) {
                    saved.returnToNavigator = false;
                }
            });
            topbar.insertBefore(back, main);
            if (firstEnhancement) {
                notify(false);
            }
        }
    }

    // The grouped mobile list exposes .time instead of a stable timestamp on older builds.
    function recentTime(row, now) {
        var raw = row.getAttribute("data-updated-at");
        var t = row.querySelector("time[datetime]");
        if (t) raw = t.getAttribute("datetime");
        if (raw) {
            var stamp = /^\d+$/.test(raw) ? Number(raw) : Date.parse(raw);
            if (isFinite(stamp)) return stamp < 1e11 ? stamp * 1000 : stamp;
        }
        var label = (text(row.querySelector(".time")) || "").toLowerCase();
        if (/^(now|just now|刚刚|刚才|今天)$/.test(label)) return now;
        var m = /^(\d+)\s*(s|m|h|d|w|mo|y|秒|分钟|小时|天|周)(?: ago|前)?$/.exec(label);
        if (m) return now - Number(m[1]) * 1000 * ({
            s:1, m:60, h:3600, d:86400, w:604800, mo:2592000, y:31536000,
            秒:1, 分钟:60, 小时:3600, 天:86400, 周:604800
        })[m[2]];
        var date = new Date(now);
        if (/^(昨天|yesterday)$/.test(label)) return date.setHours(-12,0,0,0);
        m = /^(\d{1,2}):(\d{2})$/.exec(label);
        if (m) return date.setHours(+m[1],+m[2],0,0);
        m = /^(\d{1,2})[/-](\d{1,2})$/.exec(label);
        if (m) {
            date.setMonth(+m[1]-1,+m[2]);
            if (date.getTime()>now) date.setFullYear(date.getFullYear()-1);
            return date.getTime();
        }
        return 0;
    }

    function recentSessions(dialog) {
        var list = dialog.querySelector(".mlist");
        var section = dialog.querySelector("[data-ka01-recent]");
        if (!list) {
            if (section) section.remove();
            return;
        }
        var now = Date.now(), rows = [], seen = new Set();
        list.querySelectorAll(".mgroup .srow").forEach(function (row, order) {
            var title = text(row.querySelector(".t"));
            var id = row.getAttribute("data-session-id");
            if (!title || (id && seen.has(id))) return;
            if (id) seen.add(id);
            rows.push({ row:row, title:title, time:recentTime(row, now), order:order });
        });
        rows.sort(function(a,b) { return b.time-a.time || a.order-b.order; });
        rows = rows.slice(0,3);
        if (!rows.length) {
            if (section) section.remove();
            return;
        }
        var label = /^en/i.test(document.documentElement.lang) ? "Recent" : "最近";
        if (!section) {
            section = document.createElement("section");
            section.setAttribute("data-ka01-recent", "");
            section.appendChild(document.createElement("strong"));
            list.after(section);
        }
        if (section.firstChild.textContent !== label) section.firstChild.textContent = label;
        if (list.nextElementSibling !== section) list.after(section);
        var buttons = section.querySelectorAll("button");
        for (var i=rows.length; i<buttons.length; ++i) buttons[i].remove();
        rows.forEach(function (entry,index) {
            var button = buttons[index];
            if (!button) {
                button = document.createElement("button");
                button.type = "button";
                button.appendChild(document.createElement("span"));
                button.addEventListener("click", function () {
                    var row = this.sourceRow;
                    if (current === dialog && row && dialog.contains(row)) row.click();
                });
                section.appendChild(button);
            }
            button.sourceRow = entry.row;
            var span = button.firstChild;
            if (span.textContent !== entry.title) span.textContent = entry.title;
            var project = text(entry.row.closest(".mgroup").querySelector(".mgh-name"));
            button.setAttribute("aria-label", project + " · " + entry.title);
            button.setAttribute("aria-current", String(entry.row.classList.contains("cur")));
            button.classList.toggle("ka01-session-running", entry.row.classList.contains("ka01-session-running"));
        });
    }

    var restoring = false, desiredSession = "", wasOffline = false;
    function restoreDestination(dialog) {
        var offline = document.querySelector("section.offline-page #offline-title");
        var down = !!offline && visible(offline);
        if (down !== wasOffline) {
            wasOffline = down;
            if (window.AndroidNavigation && window.AndroidNavigation.offline) {
                window.AndroidNavigation.offline(down);
            }
        }
        if (!restoring || down) return;
        if (dialog) { restoring = false; return; }
        if (!window.matchMedia("(max-width: 640px)").matches || topPopup()) return;
        var main = document.querySelector(".topbar > button.tb-main[aria-label]");
        if (!main || !visible(main) || OPEN_LABELS.indexOf(main.getAttribute("aria-label")) < 0) return;
        restoring = false;
        // Let the official page load a valid session. A missing/deleted one falls back to projects.
        if (desiredSession && location.pathname.endsWith("/sessions/" + desiredSession)) {
            if (!main.querySelector(".tt")) { restoring = true; return; }
            return;
        }
        main.click();
    }

    function enhance() {
        scheduled = false;
        enhanceConversationTopbar();
        var dialog = findDialog();
        restoreDestination(dialog);
        if (!dialog) {
            if (current) {
                if (visible(current) || !saved.returnToNavigator) {
                    saveState();
                }
                clearMarker();
            }
            return;
        }
        if (current && current !== dialog) {
            clearMarker();
        }
        current = dialog;
        dialog.setAttribute("data-ka01-project-nav", "true");
        ensureProjectTopbar(dialog);
        var overlay = dialog.closest('.ui-dialog__overlay, .sheet-root');
        if (overlay) {
            overlay.setAttribute("data-ka01-nav-overlay", "true");
        }
        var tab = projectTab(dialog);
        if (tab) {
            var selected = tab.getAttribute("aria-selected") === "true"
                || tab.getAttribute("aria-pressed") === "true"
                || tab.getAttribute("data-state") === "active";
            if (!selected && !dialog.hasAttribute("data-ka01-projects-defaulted")) {
                dialog.setAttribute("data-ka01-projects-defaulted", "true");
                tab.click();
            }
            var tablist = tab.closest('.view-tabs') || tab.closest('[role="tablist"], [role="group"]') || tab.parentElement;
            if (tablist) {
                tablist.setAttribute("data-ka01-project-tabs", "true");
            }
        }
        markRows(dialog);
        recentSessions(dialog);
        notify(true);
        if (!dialog.hasAttribute("data-ka01-restored")) {
            dialog.setAttribute("data-ka01-restored", "true");
            requestAnimationFrame(function () {
                requestAnimationFrame(restoreState);
            });
        }
    }

    function schedule() {
        if (scheduled) {
            return;
        }
        scheduled = true;
        requestAnimationFrame(enhance);
    }

    function closeCurrent() {
        if (!current) {
            return false;
        }
        if (!visible(current)) {
            clearMarker();
            return false;
        }
        saveState();
        var close = current.querySelector('.ui-dialog__close, button[aria-label="关闭"], button[aria-label="Close"]');
        if (close) {
            close.click();
        } else {
            current.dispatchEvent(new KeyboardEvent("keydown", {key: "Escape", bubbles: true}));
        }
        saved.returnToNavigator = false;
        clearMarker();
        return true;
    }

    function openNavigator() {
        if (current && !visible(current)) {
            clearMarker();
        }
        var controls = document.querySelectorAll('button[aria-label], [role="button"][aria-label]');
        for (var i = 0; i < controls.length; i++) {
            var label = controls[i].getAttribute("aria-label") || "";
            if ((OPEN_LABELS.indexOf(label) >= 0 || label.indexOf("切换会话") >= 0 || label.indexOf("Switch session") >= 0) && visible(controls[i])) {
                controls[i].click();
                schedule();
                return true;
            }
        }
        return false;
    }

    var pressedRow = null;
    var pressedPointerId = null;

    function clearPressed() {
        if (pressedRow) {
            pressedRow.removeAttribute("data-ka01-session-pressed");
        }
        pressedRow = null;
        pressedPointerId = null;
    }

    function pointerSessionRow(target) {
        if (!current || !visible(current)) {
            return null;
        }
        var rows = sessionRows(current);
        for (var i = 0; i < rows.length; i++) {
            if (rows[i].contains(target)) {
                return rows[i];
            }
        }
        return null;
    }

    document.addEventListener("pointerdown", function (event) {
        if (event.isPrimary === false || (event.pointerType === "mouse" && event.button !== 0)) {
            return;
        }
        var row = pointerSessionRow(event.target);
        clearPressed();
        if (row) {
            pressedRow = row;
            pressedPointerId = event.pointerId;
            row.setAttribute("data-ka01-session-pressed", "true");
        }
    }, {capture: true, passive: true});

    function finishPointer(event) {
        if (pressedPointerId === null || event.pointerId === pressedPointerId) {
            clearPressed();
        }
    }

    document.addEventListener("pointerup", finishPointer, {capture: true, passive: true});
    document.addEventListener("pointercancel", finishPointer, {capture: true, passive: true});
    document.addEventListener("pointerout", function (event) {
        if (pressedRow && event.pointerId === pressedPointerId
            && (!event.relatedTarget || !pressedRow.contains(event.relatedTarget))) {
            clearPressed();
        }
    }, {capture: true, passive: true});
    document.addEventListener("scroll", function (event) {
        if (pressedRow && current && current.contains(event.target)) {
            clearPressed();
        }
    }, {capture: true, passive: true});
    window.addEventListener("blur", clearPressed);
    document.addEventListener("visibilitychange", function () {
        if (document.hidden) {
            clearPressed();
        }
    }, {passive: true});

    document.addEventListener("click", function (event) {
        if (!current || !current.contains(event.target)) {
            return;
        }
        var target = event.target;
        var sessions = sessionRows(current);
        for (var i = 0; i < sessions.length; i++) {
            if (sessions[i].contains(target)) {
                saveState();
                saved.returnToNavigator = true;
                return;
            }
        }
        setTimeout(saveState, 0);
    }, true);

    function mainRemote() {
        return current || document.querySelector('[data-ka01-conversation-topbar]');
    }

    function hasEditableContent(dialog) {
        var fields = dialog.querySelectorAll('input, textarea, select, [contenteditable="true"]');
        for (var i = 0; i < fields.length; i++) {
            if (!visible(fields[i])) {
                continue;
            }
            if (fields[i].tagName === "INPUT") {
                var type = (fields[i].getAttribute("type") || "text").toLowerCase();
                if (type === "checkbox" || type === "radio" || type === "range"
                    || type === "button" || type === "submit" || type === "reset") {
                    continue;
                }
            }
            return true;
        }
        return false;
    }

    function closePopup(dialog) {
        if (hasEditableContent(dialog)) {
            return false;
        }
        var controls = dialog.querySelectorAll('.ui-dialog__close, .sheet-grab, .sheet-back, button[aria-label="关闭"], button[aria-label="Close"]');
        for (var i = 0; i < controls.length; i++) {
            if (visible(controls[i]) && !controls[i].disabled
                && controls[i].getAttribute("aria-disabled") !== "true") {
                controls[i].click();
                return true;
            }
        }
        return false;
    }

    function topPopup() {
        var dialogs = document.querySelectorAll('.ui-dialog[role="dialog"], .sheet-panel[role="dialog"]');
        for (var i = dialogs.length - 1; i >= 0; i--) {
            if (visible(dialogs[i]) && dialogs[i] !== current) {
                return dialogs[i];
            }
        }
        return null;
    }

    window.__ka01ProjectNavigation = {
        restore: function (session) {
            desiredSession = session || "";
            restoring = true;
            schedule();
        },
        back: function () {
            if (!mainRemote()) {
                return false;
            }
            var popup = topPopup();
            if (popup) {
                closePopup(popup);
                return true;
            }
            if (current && visible(current)) {
                return "home";
            }
            if (openNavigator()) {
                saved.returnToNavigator = false;
                return true;
            }
            return false;
        },
        reset: function () {
            clearMarker();
            saved.returnToNavigator = false;
        }
    };

    var observer = new MutationObserver(function (changes) {
        if (!current && !restoring && changes.every(function (c) { return c.type === "characterData"; })) return;
        var dialog = findDialog();
        if (dialog) {
            notify(true);
        } else if (current && !visible(current)) {
            if (!saved.returnToNavigator) {
                saveState();
            }
            clearMarker();
        }
        schedule();
    });
    observer.observe(document.documentElement, {
        childList: true,
        subtree: true,
        attributes: true,
        characterData: true,
        attributeFilter: ["class", "hidden", "aria-expanded", "aria-selected", "data-state", "data-status", "data-updated-at"]
    });
    schedule();
})()
