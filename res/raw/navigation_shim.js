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
    var NEW_PROJECT_LABELS = ["新建项目", "添加项目", "New Project", "New project", "Add Project", "Add project"];
    var OPEN_LABELS = ["切换会话 / 项目", "Switch session / project"];
    var SETTINGS_LABELS = ["会话设置", "Session settings", "Session Settings"];
    var MODERN_GROUP_LABELS = ["按项目", "Group by project", "By project"];
    var MODERN_SESSION_TAB_LABELS = ["对话", "Sessions", "Chats"];
    var MODERN_PROJECT_TAB_LABELS = ["项目", "Projects"];
    var MODERN_DEVICE_TAB_LABELS = ["设备", "Devices"];
    var MODERN_BACK_LABELS = ["返回", "Back"];
    var modernShell = null;
    var modernConversation = null;
    var modernCover = null;
    var modernAddReturnHome = false;
    var modernAddCoverOpened = false;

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
  [data-ka01-modern-shell] > .ms-sidebar > .ms-list-head,
  [data-ka01-modern-shell] > .ms-bottom-tabs,
  [data-ka01-modern-shell] > .ms-rail,
  [data-ka01-modern-shell] .msl-controls > .msl-seg {
    display: none !important;
  }
  [data-ka01-modern-shell] > .ms-sidebar[data-ka01-modern-home] {
    flex-direction: column !important;
    height: 100% !important;
    min-height: 0 !important;
  }
  [data-ka01-modern-home] > .ms-list-body,
  [data-ka01-modern-home] > .ms-list-body > .ms-tab-pane,
  [data-ka01-modern-home] .msl {
    flex: 1 1 auto !important;
    min-height: 0 !important;
  }
  [data-ka01-modern-home] > .ms-list-body > .ms-tab-pane {
    height: 100% !important;
  }
  [data-ka01-modern-home] .msl {
    display: flex !important;
    flex-direction: column !important;
  }
  [data-ka01-modern-home] .msl-controls,
  [data-ka01-modern-home] .ms-new-chat-bar {
    display: none !important;
  }
  [data-ka01-modern-home] .msl-scroll {
    flex: 1 1 auto !important;
    min-height: 0 !important;
    overflow-x: hidden !important;
    overflow-y: auto !important;
    overscroll-behavior: contain !important;
    -webkit-overflow-scrolling: touch !important;
  }
  [data-ka01-device-status] {
    flex: none !important;
    display: flex !important;
    align-items: center !important;
    gap: 7px !important;
    box-sizing: border-box !important;
    height: 52px !important;
    min-height: 52px !important;
    padding: 4px 20px !important;
    background: transparent !important;
    color: var(--color-text-muted) !important;
    font: 400 14px/22px var(--font-ui, sans-serif) !important;
    user-select: none !important;
    pointer-events: none !important;
  }
  [data-ka01-device-status] > svg {
    flex: none !important;
    width: 16px !important;
    height: 16px !important;
  }
  [data-ka01-device-name] {
    min-width: 0 !important;
    overflow: hidden !important;
    text-overflow: ellipsis !important;
    white-space: nowrap !important;
  }
  [data-ka01-device-online] {
    flex: none !important;
    width: 7px !important;
    height: 7px !important;
    border-radius: 50% !important;
    background: #20a66a !important;
  }
  [data-ka01-device-status][data-online="false"] [data-ka01-device-online] {
    display: none !important;
  }
  [data-ka01-device-name],
  [data-ka01-modern-home] .ka01-project-row .grp-name,
  [data-ka01-modern-home] .ka01-session-row .s-title {
    font-family: var(--markdown-font-family, var(--font-ui, sans-serif)) !important;
    font-size: var(--markdown-body-font-size, 14px) !important;
    font-weight: var(--markdown-font-weight-regular, 400) !important;
    line-height: var(--markdown-body-line-height, 22px) !important;
  }
  [data-ka01-device-name],
  [data-ka01-modern-home] .ka01-project-row .grp-name,
  [data-ka01-modern-home] .ka01-session-row .s-title {
    color: var(--color-text) !important;
  }
  [data-ka01-modern-home] .ka01-session-row.cur .s-title {
    color: var(--color-accent) !important;
  }
  [data-ka01-modern-home] .ka01-session-row .s-time {
    color: var(--color-text-faint) !important;
  }
  [data-ka01-modern-home] .s-item.ka01-session-row {
    width: 100% !important;
    max-width: 100% !important;
    margin-left: 0 !important;
    padding-left: 20px !important;
  }
  [data-ka01-modern-home] .s-item.ka01-session-row.cur,
  [data-ka01-modern-home] .s-item.ka01-session-row[data-ka01-session-pressed="true"],
  [data-ka01-modern-home] [data-ka01-recent] > button[aria-current="true"],
  [data-ka01-modern-home] [data-ka01-recent] > button:active {
    background: var(--color-accent-soft, #e8f3ff) !important;
    box-shadow: none !important;
  }
  [data-ka01-modern-home] .ka01-session-running::after {
    display: none !important;
  }
  [data-ka01-modern-home] .grp.ka01-project-row {
    min-height: 52px !important;
    margin-top: 0 !important;
    padding-top: 6px !important;
  }
  [data-ka01-modern-home] .s-item.ka01-session-row.cur .s-row-btn {
    padding-left: 0 !important;
  }
  [data-ka01-modern-home] [data-ka01-recent] {
    margin: 20px 20px 0 !important;
    font-size: var(--markdown-body-font-size, 14px) !important;
    font-weight: 400 !important;
    line-height: 22px !important;
  }
  [data-ka01-modern-home] [data-ka01-recent] > strong {
    font-weight: 500 !important;
    line-height: 22px !important;
  }
  [data-ka01-modern-home] [data-ka01-recent] > button {
    border-radius: 12px !important;
    font-weight: 400 !important;
    line-height: 22px !important;
  }
  [data-ka01-device-name],
  [data-ka01-modern-home] .ka01-project-row .grp-name,
  [data-ka01-modern-home] .ka01-session-row .s-title {
    line-height: 22px !important;
  }
  [data-ka01-modern-home] > [data-ka01-project-topbar] > .msl-search {
    flex: 1 1 auto !important;
    display: flex !important;
    min-width: 0 !important;
    height: 44px !important;
    margin: 0 !important;
  }
  [data-ka01-modern-home][data-ka01-search-open="true"] > [data-ka01-project-topbar] > [data-ka01-project-title],
  [data-ka01-modern-home][data-ka01-search-open="true"] > [data-ka01-project-topbar] > [data-ka01-modern-search],
  [data-ka01-modern-home][data-ka01-search-open="true"] > [data-ka01-project-topbar] > [data-ka01-project-menu],
  [data-ka01-modern-home] [data-ka01-search-clear] {
    display: none !important;
  }
  [data-ka01-modern-home][data-ka01-search-open="true"] > [data-ka01-project-topbar] > [data-ka01-search-clear] {
    flex: none !important;
    display: inline-flex !important;
    align-items: center !important;
    justify-content: center !important;
    width: 40px !important;
    height: 44px !important;
    padding: 0 !important;
    border: 0 !important;
    border-radius: 8px !important;
    background: transparent !important;
    color: var(--color-text-muted) !important;
  }
  [data-ka01-modern-home][data-ka01-search-open="true"] [data-ka01-search-clear]:active {
    background: var(--color-selected, rgba(0,0,0,.05)) !important;
  }
  [data-ka01-modern-home][data-ka01-pane]:not([data-ka01-pane="sessions"]) [data-ka01-modern-search] {
    display: none !important;
  }
  [data-ka01-modern-home][data-ka01-pane]:not([data-ka01-pane="sessions"]) [data-ka01-project-menu] {
    margin-left: auto !important;
  }
  [data-ka01-modern-home] [data-ka01-modern-search] {
    margin-left: auto !important;
  }
  [data-ka01-modern-menu][hidden] {
    display: none !important;
  }
  [data-ka01-modern-menu] {
    position: absolute !important;
    z-index: 40 !important;
    top: 50px !important;
    right: 8px !important;
    display: grid !important;
    width: 184px !important;
    padding: 6px !important;
    border: 1px solid var(--color-line) !important;
    border-radius: 12px !important;
    background: var(--color-surface) !important;
    box-shadow: 0 12px 32px rgba(0,0,0,.14) !important;
  }
  [data-ka01-modern-menu] > button {
    min-height: 44px !important;
    padding: 0 12px !important;
    border: 0 !important;
    border-radius: 8px !important;
    background: transparent !important;
    color: var(--color-text) !important;
    font: 400 14px/1.4 var(--font-ui, sans-serif) !important;
    text-align: left !important;
    -webkit-tap-highlight-color: transparent !important;
  }
  [data-ka01-modern-menu] > button:active {
    background: var(--color-selected, rgba(0,0,0,.05)) !important;
  }
  [data-ka01-modern-menu] > button:focus-visible,
  [data-ka01-modern-search]:focus-visible {
    outline: none !important;
    box-shadow: var(--p-focus-ring) !important;
  }
  [data-ka01-modern-home] > [data-ka01-project-topbar] {
    position: relative !important;
  }
  [data-ka01-modern-home] > [data-ka01-project-topbar] > [data-ka01-project-title] {
    position: absolute !important;
    left: 50% !important;
    max-width: calc(100% - 200px) !important;
    line-height: 22px !important;
    transform: translateX(-50%) !important;
  }
  [data-ka01-modern-shell] > .ms-chat-head[data-ka01-conversation-topbar] > .m-nav-bar {
    position: relative !important;
    box-sizing: border-box !important;
    align-items: center !important;
    height: 50px !important;
    min-height: 50px !important;
    padding-top: 0 !important;
    padding-bottom: 0 !important;
  }
  [data-ka01-modern-shell] > .ms-chat-head[data-ka01-conversation-topbar] .mch-left,
  [data-ka01-modern-shell] > .ms-chat-head[data-ka01-conversation-topbar] .mch-right {
    align-items: center !important;
    height: 44px !important;
    flex: none !important;
  }
  [data-ka01-modern-shell] > .ms-chat-head[data-ka01-conversation-topbar] .mch-right {
    margin-left: auto !important;
  }
  [data-ka01-modern-shell] > .ms-chat-head[data-ka01-conversation-topbar] .mch-center {
    position: absolute !important;
    top: 50% !important;
    left: 50% !important;
    width: max-content !important;
    max-width: calc(100% - 200px) !important;
    min-width: 0 !important;
    transform: translate(-50%, -50%) !important;
  }
  [data-ka01-modern-shell] > .ms-chat-head[data-ka01-conversation-topbar] .mch-sub {
    display: none !important;
  }
  [data-ka01-modern-shell] > .ms-chat-head[data-ka01-conversation-topbar] .mch-title {
    overflow: hidden !important;
    font-size: 16px !important;
    font-weight: 400 !important;
    line-height: 22px !important;
    text-align: center !important;
    text-overflow: ellipsis !important;
    white-space: nowrap !important;
  }
  [data-ka01-modern-shell] > .ms-chat-head[data-ka01-conversation-topbar] .mch-more-btn {
    flex: none !important;
    display: inline-flex !important;
    align-items: center !important;
    justify-content: center !important;
    width: 44px !important;
    height: 44px !important;
    padding: 0 !important;
    background: transparent !important;
    color: var(--color-text) !important;
    -webkit-tap-highlight-color: transparent !important;
  }
  [data-ka01-modern-shell] > .ms-chat-head[data-ka01-conversation-topbar] .mch-more-btn > svg {
    width: 22px !important;
    height: 22px !important;
  }
  [data-ka01-chat-menu] {
    background: transparent !important;
    transition: none !important;
    animation: none !important;
  }
  [data-ka01-chat-menu] > .sheet-scrim {
    background: transparent !important;
  }
  [data-ka01-chat-menu] > .sheet-panel {
    position: absolute !important;
    inset: 50px 8px auto auto !important;
    box-sizing: border-box !important;
    width: 184px !important;
    min-height: 0 !important;
    max-height: calc(100dvh - 60px) !important;
    padding: 6px !important;
    overflow-x: hidden !important;
    overflow-y: auto !important;
    border: 1px solid var(--color-line) !important;
    border-radius: 12px !important;
    background: var(--color-surface) !important;
    box-shadow: 0 12px 32px rgba(0,0,0,.14) !important;
    transform: none !important;
    transition: none !important;
    animation: none !important;
  }
  [data-ka01-chat-menu] .sheet-grab,
  [data-ka01-chat-menu] .sheet-head {
    display: none !important;
  }
  [data-ka01-chat-menu] .sheet-body,
  [data-ka01-chat-menu] .mch-menu-list {
    padding: 0 !important;
    overflow: visible !important;
  }
  [data-ka01-chat-menu] .mch-menu-list {
    display: grid !important;
  }
  [data-ka01-chat-menu] .m-sheet-row {
    min-height: 44px !important;
    padding: 0 12px !important;
    border: 0 !important;
    border-radius: 8px !important;
    background: transparent !important;
    color: var(--color-text) !important;
    font: 400 14px/1.4 var(--font-ui, sans-serif) !important;
    text-align: left !important;
    -webkit-tap-highlight-color: transparent !important;
  }
  [data-ka01-chat-menu] .m-sheet-row:active {
    background: var(--color-selected, rgba(0,0,0,.05)) !important;
  }
  [data-ka01-chat-menu] .m-sheet-row.is-danger {
    color: var(--color-danger, #d84a4a) !important;
  }
  .composer[data-ka01-modern-composer="true"] > .composer-card {
    grid-template-columns: 42px minmax(0, 1fr) auto auto auto !important;
    grid-template-rows: auto minmax(44px, auto) auto auto !important;
    padding: 6px !important;
    border-radius: 20px !important;
  }
  .composer[data-ka01-modern-composer="true"] > .composer-card::before {
    grid-column: 1 / -1 !important;
    grid-row: 1 / -1 !important;
    min-height: 0 !important;
    border-radius: 20px !important;
    background: var(--color-composer-bg, #f5f5f5) !important;
    border: var(--p-hairline, .5px) solid var(--color-composer-line, rgba(0,0,0,.08)) !important;
  }
  .composer[data-ka01-modern-composer="true"] > .composer-card > .cin-wrap {
    grid-column: 1 / 4 !important;
    grid-row: 2 !important;
    min-height: 44px !important;
    padding: 8px 10px 4px !important;
    align-items: flex-start !important;
  }
  .composer[data-ka01-modern-composer="true"] > .composer-card .input-row {
    align-items: flex-start !important;
  }
  .composer[data-ka01-modern-composer="true"] > .composer-card .ph,
  .composer[data-ka01-modern-composer="true"] > .composer-card .ph .ProseMirror {
    min-height: 24px !important;
    height: auto !important;
    overflow-wrap: anywhere !important;
    white-space: pre-wrap !important;
  }
  .composer[data-ka01-modern-composer="true"] > .composer-card .composer-attach {
    grid-column: 1 !important;
    grid-row: 3 !important;
    margin: 0 0 6px 6px !important;
  }
  .composer[data-ka01-modern-composer="true"] > .composer-card .perm-pill {
    display: inline-flex !important;
    align-items: center !important;
    grid-column: 2 !important;
    grid-row: 3 !important;
    min-width: 0 !important;
    max-width: 100% !important;
    height: 32px !important;
    margin: 0 4px 6px 0 !important;
    overflow: hidden !important;
    color: var(--color-text-muted) !important;
  }
  .composer[data-ka01-modern-composer="true"] > .composer-card .perm-pill > span {
    min-width: 0 !important;
    overflow: hidden !important;
    text-overflow: ellipsis !important;
    white-space: nowrap !important;
  }
  .composer[data-ka01-modern-composer="true"] .perm-dropdown {
    right: 0 !important;
    left: auto !important;
    max-width: calc(100vw - 24px) !important;
  }
  .composer[data-ka01-modern-composer="true"] .perm-dropdown.flip-down {
    top: auto !important;
    bottom: calc(100% + 8px) !important;
    max-height: min(480px, calc(100dvh - 120px)) !important;
  }
  .composer[data-ka01-modern-composer="true"] > .composer-card .model-pill {
    grid-column: 3 !important;
    grid-row: 3 !important;
    min-width: 0 !important;
    max-width: 100% !important;
    height: 32px !important;
    margin: 0 4px 6px 0 !important;
    justify-self: start !important;
  }
  .composer[data-ka01-modern-composer="true"] > .composer-card .ctx-group {
    grid-column: 4 !important;
    grid-row: 3 !important;
    margin: 0 0 6px !important;
  }
  .composer[data-ka01-modern-composer="true"] > .composer-card .toolbar-right .model-pill {
    flex: 0 1 auto !important;
    min-width: 0 !important;
  }
  .composer[data-ka01-modern-composer="true"] > .composer-card .toolbar-right .model-pill .mp-name {
    min-width: 0 !important;
    overflow: hidden !important;
    text-overflow: ellipsis !important;
    white-space: nowrap !important;
  }
  .composer[data-ka01-modern-composer="true"] > .composer-card [data-ka01-speech-mic] {
    flex: 0 0 34px !important;
    grid-column: 4 !important;
    grid-row: 2 !important;
    width: 34px !important;
    min-width: 34px !important;
    height: 34px !important;
    min-height: 34px !important;
    margin: 0 4px 6px 0 !important;
    padding: 0 !important;
    border: 0 !important;
    align-self: center !important;
    opacity: 0 !important;
    pointer-events: none !important;
  }

  .composer[data-ka01-modern-composer="true"] > .composer-card .send,
  .composer[data-ka01-modern-composer="true"] > .composer-card .stop {
    grid-column: 5 !important;
    grid-row: 2 !important;
    align-self: center !important;
    margin: 0 6px 6px 0 !important;
  }
  .u-turn .u-bub.turn-anchor .u-text {
    font-family: var(--markdown-font-family, var(--font-ui, sans-serif)) !important;
    font-size: var(--markdown-body-font-size, 14px) !important;
    font-weight: var(--markdown-font-weight-regular, 400) !important;
    line-height: var(--markdown-body-line-height, 22px) !important;
  }
}
@media (hover: none) {
  .composer[data-ka01-modern-composer] .media-thumb.is-composer .media-thumb-rm-slot {
    width: 24px !important;
    height: 24px !important;
  }
  .composer[data-ka01-modern-composer] .media-thumb.is-composer .media-thumb-rm {
    width: 24px !important;
    height: 24px !important;
    padding: 0 !important;
  }
  .composer[data-ka01-modern-composer] .media-thumb.is-composer .media-thumb-rm:before {
    top: 0 !important;
    right: 0 !important;
    width: 20px !important;
    height: 20px !important;
  }
  .composer[data-ka01-modern-composer] .media-thumb.is-composer .media-thumb-rm svg {
    top: 4px !important;
    right: 4px !important;
    width: 14px !important;
    height: 14px !important;
    transform: none !important;
  }
}
.global-preview[data-ka01-hidden-load] {
  visibility: hidden !important;
  pointer-events: none !important;
}
.file-preview [data-ka01-file-download] {
  flex: none;
  min-height: 32px;
  padding: 0 10px;
  border: var(--p-hairline, .5px) solid var(--color-line);
  border-radius: 8px;
  background: var(--color-surface);
  color: var(--color-text);
  font: 13px var(--font-ui, sans-serif);
}
[data-ka01-media-preview] {
  position: fixed !important;
  inset: 0 !important;
  z-index: 10000 !important;
  display: flex !important;
  align-items: center !important;
  justify-content: center !important;
  background: rgba(0,0,0,.88) !important;
}
[data-ka01-media-preview] > img {
  display: block !important;
  max-width: 94vw !important;
  max-height: 86vh !important;
  object-fit: contain !important;
}
[data-ka01-media-preview] > button {
  position: absolute !important;
  top: max(12px, env(safe-area-inset-top, 0px)) !important;
  right: 12px !important;
  width: 44px !important;
  height: 44px !important;
  border: 0 !important;
  border-radius: 22px !important;
  background: rgba(0,0,0,.55) !important;
  color: #fff !important;
  font: 30px/44px sans-serif !important;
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
        return dialog.querySelectorAll('.grp, [data-workspace-id]:not([data-session-id]), [data-project-id]:not([data-session-id]), [data-testid*="workspace-row"], [data-testid*="project-row"], [class*="workspace-group"], [class*="project-group"], [class*="workspace-item"], [class*="project-item"], .mgroup');
    }

    function sessionRows(dialog) {
        return dialog.querySelectorAll('.s-item, [data-session-id], [data-testid*="session-row"], [class*="session-row"], [class*="session-item"], .srow');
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

    function modernRoot() {
        var root = document.querySelector('.ms-chrome');
        if (!root) return null;
        var sidebar = root.querySelector(':scope > .ms-sidebar');
        if (!sidebar || !root.querySelector(':scope > .ms-bottom-tabs .mtb')
            || !root.querySelector(':scope > .ms-chat-head .m-nav-bar')
            || !sidebar.querySelector(':scope > .ms-list-head .ms-big-title')
            || !sidebar.querySelector('.ms-avatar-btn')
            || !sidebar.querySelector('.ms-head-circle')
            || !sidebar.querySelector('.ms-new-chat-bar .ms-new-chat-btn')
            || !sidebar.querySelector('.msl-search input[type="search"]')
            || !sidebar.querySelector('.msl-controls .msl-seg [role="tablist"]')) {
            return null;
        }
        return root;
    }

    function modernTab(root, labels) {
        var buttons = root.querySelectorAll(':scope > .ms-bottom-tabs .mtb-btn');
        for (var i = 0; i < buttons.length; i++) {
            if (exact(buttons[i], labels)) return buttons[i];
        }
        return null;
    }

    function modernShowTab(root, labels) {
        var button = modernTab(root, labels);
        if (!button) return false;
        button.click();
        schedule();
        return true;
    }

    function modernPane(sidebar) {
        if (visible(sidebar.querySelector('.msl'))) return "sessions";
        if (visible(sidebar.querySelector('.mpv'))) return "projects";
        if (visible(sidebar.querySelector('.mdv'))) return "devices";
        return "";
    }

    function modernEnglish(root) {
        var official = text(root.querySelector('.ms-new-chat-btn'));
        if (official === '新建会话') return false;
        if (official === 'New Session' || official === 'New session') return true;
        var tab = root.querySelector('.ms-bottom-tabs .mtb-btn');
        if (tab && text(tab) === '对话') return false;
        if (tab && (text(tab) === 'Sessions' || text(tab) === 'Chats')) return true;
        return /^en/i.test(document.documentElement.lang);
    }

    var modernSearchScroll = 0;
    function modernSearchInput(sidebar) {
        return sidebar.querySelector('.msl-search input[type="search"]');
    }

    function clearModernSearchInput(sidebar) {
        var input = modernSearchInput(sidebar);
        if (!input) return;
        if (input.value) {
            input.value = '';
            input.dispatchEvent(new Event('input', {bubbles:true}));
            input.dispatchEvent(new Event('change', {bubbles:true}));
        }
    }

    function setModernSearch(sidebar, open) {
        if (!sidebar) return;
        var bar = sidebar.querySelector('[data-ka01-project-topbar]');
        var input = modernSearchInput(sidebar);
        var label = input && input.closest('.msl-search');
        var clear = sidebar.querySelector('[data-ka01-search-clear]');
        var controls = sidebar.querySelector('.msl-controls');
        if (!bar || !label || !controls) return;
        if (open) {
            saveState();
            modernSearchScroll = body(sidebar).scrollTop;
            bar.insertBefore(label, bar.querySelector('[data-ka01-project-title]'));
            if (clear) bar.appendChild(clear);
            sidebar.setAttribute('data-ka01-search-open', 'true');
        } else {
            clearModernSearchInput(sidebar);
            if (input) input.blur();
            controls.insertBefore(label, controls.firstChild);
            if (clear) controls.appendChild(clear);
            sidebar.removeAttribute('data-ka01-search-open');
        }
        var button = sidebar.querySelector('[data-ka01-modern-search]');
        if (button) button.setAttribute('aria-label', open ? '收起搜索' : '搜索会话');
        if (open) {
            requestAnimationFrame(function () {
                var field = modernSearchInput(sidebar);
                if (field && visible(field)) field.focus();
            });
        } else {
            requestAnimationFrame(function () {
                requestAnimationFrame(function () {
                    restoreState();
                    body(sidebar).scrollTop = modernSearchScroll;
                    recentSessions(sidebar);
                });
            });
        }
    }

    function ensureModernSearch(sidebar) {
        var bar = sidebar.querySelector('[data-ka01-project-topbar]');
        if (!bar) return;
        if (!bar.querySelector('[data-ka01-modern-search]')) {
            var search = document.createElement('button');
            search.type = 'button';
            search.setAttribute('data-ka01-modern-search', 'true');
            search.setAttribute('aria-label', '搜索会话');
            search.innerHTML = '<svg viewBox="0 0 24 24" aria-hidden="true"><circle cx="10.8" cy="10.8" r="6.3" fill="none" stroke="currentColor" stroke-width="1.8"/><path d="m15.6 15.6 4.1 4.1" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"/></svg>';
            search.addEventListener('click', function (event) {
                event.preventDefault();
                event.stopPropagation();
                setModernSearch(sidebar, !sidebar.hasAttribute('data-ka01-search-open'));
            });
            var menu = bar.querySelector('[data-ka01-project-menu]');
            bar.insertBefore(search, menu || null);
        }
        if (!sidebar.querySelector('[data-ka01-search-clear]')) {
            var clear = document.createElement('button');
            clear.type = 'button';
            clear.setAttribute('data-ka01-search-clear', 'true');
            clear.setAttribute('aria-label', '清空并收起搜索');
            clear.innerHTML = '<svg viewBox="0 0 24 24" width="20" height="20" aria-hidden="true"><path d="m7 7 10 10M17 7 7 17" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"/></svg>';
            clear.addEventListener('click', function (event) {
                event.preventDefault();
                event.stopPropagation();
                setModernSearch(sidebar, false);
            });
            var controls = sidebar.querySelector('.msl-controls');
            if (controls) controls.appendChild(clear);
        }
    }

    function closeModernMenu(sidebar) {
        if (!sidebar) return;
        var menu = sidebar.querySelector('[data-ka01-modern-menu]');
        if (menu) menu.hidden = true;
        var button = sidebar.querySelector('[data-ka01-project-menu]');
        if (button) button.setAttribute('aria-expanded', 'false');
    }

    function modernOfficialAction(root, sidebar, action) {
        closeModernMenu(sidebar);
        if (action === 'native') {
            if (window.AndroidNavigation && window.AndroidNavigation.showMenu) window.AndroidNavigation.showMenu();
            return;
        }
        if (action === 'new') {
            var create = sidebar.querySelector('.ms-new-chat-btn');
            if (create) create.click();
            return;
        }
        if (action === 'settings') {
            var settings = sidebar.querySelector('.ms-avatar-btn');
            if (settings) settings.click();
            return;
        }
        modernShowTab(root, action === 'devices' ? MODERN_DEVICE_TAB_LABELS : MODERN_PROJECT_TAB_LABELS);
        if (action === 'add') {
            modernAddReturnHome = true;
            modernAddCoverOpened = false;
            requestAnimationFrame(function () {
                var add = sidebar.querySelector('.ms-head-circle');
                if (add && NEW_PROJECT_LABELS.indexOf(add.getAttribute('aria-label') || '') >= 0) add.click();
            });
        }
    }

    function toggleModernMenu(root, sidebar) {
        var menu = sidebar.querySelector('[data-ka01-modern-menu]');
        var english = modernEnglish(sidebar);
        var actions = [
            {key:'new', label:english ? 'New session' : '新建会话'},
            {key:'add', label:english ? 'New project' : '新建项目'},
            {key:'projects', label:english ? 'Projects' : '项目管理'},
            {key:'devices', label:english ? 'Remote devices' : '远控设备管理'},
            {key:'settings', label:english ? 'Kimi Code settings' : 'Kimi Code 设置'},
            {key:'native', label:english ? 'Refresh / sign-in state' : '刷新与登录状态'}
        ];
        if (!menu) {
            menu = document.createElement('div');
            menu.setAttribute('data-ka01-modern-menu', 'true');
            menu.setAttribute('role', 'menu');
            menu.hidden = true;
            actions.forEach(function (action) {
                var button = document.createElement('button');
                button.type = 'button';
                button.setAttribute('role', 'menuitem');
                button.setAttribute('data-ka01-modern-action', action.key);
                button.textContent = action.label;
                button.addEventListener('click', function (event) {
                    event.preventDefault();
                    event.stopPropagation();
                    modernOfficialAction(root, sidebar, action.key);
                });
                menu.appendChild(button);
            });
            sidebar.appendChild(menu);
            document.addEventListener('click', function (event) {
                var more = sidebar.querySelector('[data-ka01-project-menu]');
                if (!menu.contains(event.target) && (!more || !more.contains(event.target))) closeModernMenu(sidebar);
            }, true);
        }
        actions.forEach(function (action) {
            var item = menu.querySelector('[data-ka01-modern-action="' + action.key + '"]');
            if (item && item.textContent !== action.label) item.textContent = action.label;
        });
        menu.hidden = !menu.hidden;
        var more = sidebar.querySelector('[data-ka01-project-menu]');
        if (more) more.setAttribute('aria-expanded', String(!menu.hidden));
    }

    function ensureModernDeviceStatus(root, sidebar) {
        var row = sidebar.querySelector('[data-ka01-device-status]');
        var name = text(root.querySelector('.mdv-cur-name'));
        if (!name || name === '设备' || name === 'Device' || name === 'Devices') {
            if (row) row.remove();
            return;
        }
        if (!row) {
            row = document.createElement('div');
            row.setAttribute('data-ka01-device-status', 'true');
            row.innerHTML = '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M4 5h16v11H4z M9 20h6m-3-4v4" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"/></svg><span data-ka01-device-name></span><span data-ka01-device-online aria-hidden="true"></span>';
            var list = sidebar.querySelector('.msl-scroll');
            if (list) list.before(row);
        }
        var online = /(^|\s)(在线|Online)(\s|$|·)/i.test(text(root.querySelector('.mdv-cur-sub')));
        row.setAttribute('data-online', String(online));
        row.setAttribute('aria-label', name + (online ? '，在线' : ''));
        var label = row.querySelector('[data-ka01-device-name]');
        if (label.textContent !== name) label.textContent = name;
    }

    function ensureModernGroupIcons(sidebar) {
        var buttons = sidebar.querySelectorAll('.grp-add');
        for (var i = 0; i < buttons.length; i++) {
            if (buttons[i].querySelector('svg[data-ka01-chat-new]')) continue;
            buttons[i].innerHTML = '<svg data-ka01-chat-new="true" viewBox="0 0 24 24" width="18" height="18" aria-hidden="true"><path d="M5 5h14v11H9l-4 4V5Z M12 8v5m-2.5-2.5h5" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"/></svg>';
        }
    }

    function modernHome(root, sidebar, pane) {
        if (modernAddReturnHome && modernAddCoverOpened && pane === 'projects') {
            modernAddReturnHome = false;
            modernAddCoverOpened = false;
            modernShowTab(root, MODERN_SESSION_TAB_LABELS);
            return;
        }
        modernConversation = null;
        modernCover = null;
        enhanceModernComposer();
        if (current && !current.hasAttribute('data-ka01-modern-home')) clearMarker();
        current = sidebar;
        sidebar.setAttribute('data-ka01-modern-home', 'true');
        sidebar.setAttribute('data-ka01-project-nav', 'true');
        sidebar.setAttribute('data-ka01-pane', pane);
        ensureProjectTopbar(sidebar);
        ensureModernSearch(sidebar);
        if (pane === 'sessions') {
            var groupTab = null;
            var tabs = sidebar.querySelectorAll('.msl-seg [role="tab"]');
            for (var i = 0; i < tabs.length; i++) {
                if (exact(tabs[i], MODERN_GROUP_LABELS)) groupTab = tabs[i];
            }
            if (groupTab && groupTab.getAttribute('aria-selected') !== 'true'
                && !sidebar.hasAttribute('data-ka01-modern-grouped')) {
                sidebar.setAttribute('data-ka01-modern-grouped', 'true');
                groupTab.click();
            }
            ensureModernDeviceStatus(root, sidebar);
            ensureModernGroupIcons(sidebar);
            markRows(sidebar);
            recentSessions(sidebar);
        }
        var title = sidebar.querySelector('[data-ka01-project-title]');
        if (title) {
            var label = pane === 'sessions' ? '项目'
                : pane === 'projects' ? (modernEnglish(sidebar) ? 'Project management' : '项目管理')
                : (modernEnglish(sidebar) ? 'Device management' : '设备管理');
            if (pane === 'sessions') {
                try {
                    if (window.AndroidNavigation && window.AndroidNavigation.projectTitle) {
                        label = window.AndroidNavigation.projectTitle() || label;
                    }
                } catch (e) {}
            }
            if (title.textContent !== label) title.textContent = label;
        }
        notify(true);
        if (!sidebar.hasAttribute('data-ka01-restored')) {
            sidebar.setAttribute('data-ka01-restored', 'true');
            requestAnimationFrame(function () { requestAnimationFrame(restoreState); });
        }
    }

    function enhanceModernChatMenu() {
        var roots = document.querySelectorAll('.sheet-root');
        for (var i = 0; i < roots.length; i++) {
            if (modernConversation && visible(modernConversation) && roots[i].querySelector('.mch-menu-list')) {
                roots[i].setAttribute('data-ka01-chat-menu', 'true');
            } else {
                roots[i].removeAttribute('data-ka01-chat-menu');
            }
        }
    }

    function ensureModernChatIcon(chat) {
        var more = chat.querySelector('.mch-more-btn');
        if (!more || more.querySelector('svg[data-ka01-chat-more]')) return;
        more.innerHTML = '<svg data-ka01-chat-more="true" viewBox="0 0 24 24" aria-hidden="true"><path d="M12 5.2 m-1.6 0 a1.6 1.6 0 1 0 3.2 0 a1.6 1.6 0 1 0 -3.2 0 Z M12 12 m-1.6 0 a1.6 1.6 0 1 0 3.2 0 a1.6 1.6 0 1 0 -3.2 0 Z M12 18.8 m-1.6 0 a1.6 1.6 0 1 0 3.2 0 a1.6 1.6 0 1 0 -3.2 0 Z" fill="currentColor"/></svg>';
    }

    var speechOwner = null;
    var speechDraftSnapshot = "";
    var speechComposerOwner = "";
    var speechAnchorScheduled = false;

    function ensureModernSpeechMic(composer) {
        var right = composer.querySelector('.toolbar-right');
        if (!right || right.querySelector('[data-ka01-speech-mic]')) return;
        var mic = document.createElement('button');
        mic.type = 'button';
        mic.tabIndex = -1;
        mic.setAttribute('aria-hidden', 'true');
        mic.setAttribute('data-ka01-speech-mic', 'true');
        mic.innerHTML = '<svg viewBox="0 0 24 24" aria-hidden="true"><rect x="9" y="3" width="6" height="12" rx="3" fill="none" stroke="currentColor" stroke-width="1.7"/><path d="M5 11a7 7 0 0 0 14 0M12 18v3M8 21h8" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round"/></svg>';
        var send = right.querySelector('.send, .stop');
        if (send && send.parentNode) send.parentNode.insertBefore(mic, send);
        else right.appendChild(mic);
    }

    function scheduleSpeechAnchor() {
        if (speechAnchorScheduled) return;
        speechAnchorScheduled = true;
        requestAnimationFrame(function () {
            speechAnchorScheduled = false;
            if (!window.AndroidSpeechUI) return;
            var mic = document.querySelector('.composer[data-ka01-modern-composer] [data-ka01-speech-mic]');
            if (window.top === window.self && !filePreviewPage()
                && !document.querySelector('[data-ka01-media-preview]') && mic && mic.getClientRects().length) {
                var rect = mic.getBoundingClientRect();
                window.AndroidSpeechUI.setAnchor(rect.left, rect.top, rect.width, rect.height);
            } else {
                window.AndroidSpeechUI.clear();
            }
        });
    }

    window.__ka01Speech = {
        begin: function (generation, owner) {
            speechOwner = { generation: generation, owner: owner };
            speechDraftSnapshot = "";
        },
        cancel: function () {
            speechOwner = null;
            speechDraftSnapshot = "";
        },
        isAnchorTrusted: function () {
            var mic = document.querySelector('.composer[data-ka01-modern-composer] [data-ka01-speech-mic]');
            return window.top === window.self && !filePreviewPage()
                && !document.querySelector('[data-ka01-media-preview]') && !!(mic && mic.getClientRects().length);
        },
        insert: function (generation, owner, value) {
            if (!speechOwner || speechOwner.generation !== generation || speechOwner.owner !== owner
                || location.href !== owner) return false;
            var editor = document.querySelector('.composer[data-ka01-modern-composer] .ProseMirror');
            speechOwner = null;
            if (!editor || typeof value !== 'string' || !value.trim()) return false;
            editor.focus();
            var prefix = editor.textContent && !/\s$/.test(editor.textContent) ? ' ' : '';
            var inserted = document.execCommand('insertText', false, prefix + value.trim()) === true;
            if (!inserted || editor.textContent.indexOf(value.trim()) < 0) return false;
            speechDraftSnapshot = editor.textContent;
            return true;
        },
        canSend: function (owner) {
            if (!speechDraftSnapshot || location.href !== owner) return false;
            var editor = document.querySelector('.composer[data-ka01-modern-composer] .ProseMirror');
            if (!editor || editor.textContent !== speechDraftSnapshot || !speechDraftSnapshot.trim()) return false;
            var send = document.querySelector('.composer[data-ka01-modern-composer] .send');
            var stop = document.querySelector('.composer[data-ka01-modern-composer] .stop');
            return !!(send && send.getClientRects().length && !send.disabled
                && send.getAttribute('aria-disabled') !== 'true'
                && (!stop || !stop.getClientRects().length));
        }
    };

    function enhanceModernComposer() {
        var nextOwner = modernConversation && visible(modernConversation) ? location.href : "";
        if (speechComposerOwner !== nextOwner) {
            var oldMics = document.querySelectorAll('[data-ka01-speech-mic]');
            for (var i = 0; i < oldMics.length; i++) oldMics[i].remove();
            speechOwner = null;
            speechDraftSnapshot = "";
            speechComposerOwner = nextOwner;
            if (window.AndroidSpeechUI) window.AndroidSpeechUI.clear();
        }
        var marked = document.querySelectorAll('.composer[data-ka01-new-draft], .composer[data-ka01-modern-composer]');
        for (var j = 0; j < marked.length; j++) {
            marked[j].removeAttribute('data-ka01-new-draft');
            marked[j].removeAttribute('data-ka01-modern-composer');
        }
        if (!modernConversation || !visible(modernConversation)) return;
        var draft = location.pathname.indexOf('/sessions/') < 0
            && new URLSearchParams(location.search).get('mView') === 'chat';
        var composers = document.querySelectorAll('.composer');
        for (var j = 0; j < composers.length; j++) {
            if (visible(composers[j]) && composers[j].querySelector(':scope > .composer-card > .cin-wrap .ph')
                && composers[j].querySelector(':scope > .composer-card > .toolbar .composer-attach')
                && composers[j].querySelector(':scope > .composer-card > .toolbar .send')) {
                composers[j].setAttribute('data-ka01-modern-composer', 'true');
                ensureModernSpeechMic(composers[j]);
                if (draft) composers[j].setAttribute('data-ka01-new-draft', 'true');
            }
        }
        scheduleSpeechAnchor();
    }

    function enhanceModern() {
        var root = modernRoot();
        if (!root) {
            modernShell = null;
            modernConversation = null;
            modernCover = null;
            return false;
        }
        modernShell = root;
        var sidebar = root.querySelector(':scope > .ms-sidebar');
        var chat = root.querySelector(':scope > .ms-chat-head');
        var cover = root.querySelector(':scope > .ms-cover');
        var chatReady = visible(chat) && chat.querySelector('.mch-left .mch-back') && chat.querySelector('.mch-center .mch-title')
            && chat.querySelector('.mch-right');
        var coverReady = visible(cover) && cover.querySelector('.ms-cover-back') && cover.querySelector('.ms-cover-title');
        var pane = visible(sidebar) ? modernPane(sidebar) : '';
        if (!chatReady && !coverReady && !pane) return true;
        root.setAttribute('data-ka01-modern-shell', 'true');
        enhanceModernChatMenu();
        if (chatReady) {
            modernConversation = chat;
            modernCover = null;
            ensureModernChatIcon(chat);
            chat.setAttribute('data-ka01-conversation-topbar', 'true');
            enhanceModernComposer();
            notify(false);
            if (restoring) restoring = false;
            return true;
        }
        modernConversation = null;
        enhanceModernComposer();
        if (coverReady) {
            modernCover = cover;
            if (modernAddReturnHome) modernAddCoverOpened = true;
            cover.setAttribute('data-ka01-modern-cover', 'true');
            notify(false);
            return true;
        }
        modernCover = null;
        modernHome(root, sidebar, pane);
        if (restoring) {
            if (!desiredSession || !location.pathname.endsWith('/sessions/' + desiredSession)) restoring = false;
        }
        return true;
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
        return dialog.querySelector('.msl-scroll, .ui-dialog__body, .sheet-body') || dialog;
    }

    function rowKey(row, index) {
        if (row.classList.contains('grp')) {
            return 'grp:' + text(row.querySelector('.grp-name'));
        }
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
            if (rows[i].classList.contains('grp')) {
                var modernContent = rows[i].querySelector('.grp-body');
                saved.expanded[rowKey(rows[i], i)] = !!modernContent && modernContent.style.display !== 'none';
                continue;
            }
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
            if (rows[i].classList.contains('grp')) {
                var modernContent = rows[i].querySelector('.grp-body');
                var modernExpanded = !!modernContent && modernContent.style.display !== 'none';
                var modernControl = rows[i].querySelector('.grp-hd');
                if (modernExpanded !== wanted && modernControl) modernControl.click();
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
            var running = row.querySelector('.tag-run, .kw-dot--running, [data-status="running"], [data-state="running"], [data-session-status="running"], .t.run');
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
        menu.setAttribute("data-ka01-project-menu", "true");
        menu.setAttribute("aria-expanded", "false");
        menu.innerHTML = '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M12 5.2 m-1.6 0 a1.6 1.6 0 1 0 3.2 0 a1.6 1.6 0 1 0 -3.2 0 Z M12 12 m-1.6 0 a1.6 1.6 0 1 0 3.2 0 a1.6 1.6 0 1 0 -3.2 0 Z M12 18.8 m-1.6 0 a1.6 1.6 0 1 0 3.2 0 a1.6 1.6 0 1 0 -3.2 0 Z" fill="currentColor"/></svg>';
        menu.addEventListener("click", function (event) {
            event.preventDefault();
            event.stopPropagation();
            if (dialog.hasAttribute('data-ka01-modern-home')) {
                var root = dialog.closest('.ms-chrome');
                if (root) toggleModernMenu(root, dialog);
                return;
            }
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
        var label = (text(row.querySelector(".time, .s-time")) || "").toLowerCase();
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
        var modern = dialog.hasAttribute('data-ka01-modern-home');
        var list = dialog.querySelector(modern ? '.msl-scroll' : '.mlist');
        var section = dialog.querySelector("[data-ka01-recent]");
        if (!list) {
            if (section) section.remove();
            return;
        }
        if (modern && modernSearchInput(dialog).value) {
            if (section) section.remove();
            return;
        }
        var now = Date.now(), rows = [], seen = new Set();
        list.querySelectorAll(modern ? '.grp .s-item' : '.mgroup .srow').forEach(function (row, order) {
            var title = text(row.querySelector(modern ? '.s-title' : '.t'));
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
        var label = modern ? (modernEnglish(dialog) ? 'Recent' : '最近')
            : (/^en/i.test(document.documentElement.lang) ? "Recent" : "最近");
        if (!section) {
            section = document.createElement("section");
            section.setAttribute("data-ka01-recent", "");
            section.appendChild(document.createElement("strong"));
            if (modern) list.appendChild(section); else list.after(section);
        }
        if (section.firstChild.textContent !== label) section.firstChild.textContent = label;
        if (modern) {
            if (list.lastElementChild !== section) list.appendChild(section);
        } else if (list.nextElementSibling !== section) list.after(section);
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
            button.sourceRow = modern ? entry.row.querySelector('.s-row-btn') : entry.row;
            var span = button.firstChild;
            if (span.textContent !== entry.title) span.textContent = entry.title;
            var group = modern ? entry.row.closest('.grp') : entry.row.closest('.mgroup');
            var project = group ? text(group.querySelector(modern ? '.grp-name' : '.mgh-name')) : '';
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
        enhanceFileDownload();
        if (enhanceModern()) return;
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

    function officialSettingsBack() {
        var home = document.querySelector('.pref-home');
        if (!home || !visible(home)) return null;
        var buttons = home.querySelectorAll('.pref-topbar button[aria-label]');
        for (var i = 0; i < buttons.length; i++) {
            if (visible(buttons[i]) && MODERN_BACK_LABELS.indexOf(buttons[i].getAttribute('aria-label') || '') >= 0) {
                return buttons[i];
            }
        }
        return null;
    }

    function filePreviewPage() {
        var preview = document.querySelector('.global-preview.open.mobile .file-preview');
        return visible(preview) ? preview : null;
    }

    function filePreviewBack() {
        var preview = filePreviewPage();
        if (!preview) return null;
        var panel = preview.closest('.global-preview');
        var officialBack = panel && panel.querySelector('.ptb-back');
        if (visible(officialBack)) return officialBack;
        var buttons = document.querySelectorAll('.global-preview.open.mobile button[aria-label], .ms-chat-head button[aria-label]');
        for (var i = 0; i < buttons.length; i++) {
            if (!visible(buttons[i]) || MODERN_BACK_LABELS.indexOf(buttons[i].getAttribute('aria-label') || '') < 0) continue;
            var rect = buttons[i].getBoundingClientRect();
            if (rect.left <= 120 && rect.top <= 160) return buttons[i];
        }
        return true;
    }

    function mainRemote() {
        return current || modernConversation || modernCover || officialSettingsBack() || filePreviewPage()
            || document.querySelector('[data-ka01-conversation-topbar]');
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
        if (modernRoot()) {
            document.dispatchEvent(new KeyboardEvent('keydown', {key:'Escape', bubbles:true, cancelable:true}));
            return true;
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

    var fileDownloadBusy = false;
    var fileDownloadSequence = 0;
    var directDownload = null;
    var allowOfficialFileClick = false;
    var FILE_DOWNLOAD_MAX = 50 * 1024 * 1024;
    var DIRECT_FILE_EXTENSIONS = ['pdf','doc','docx','xls','xlsx','ppt','pptx','zip','rar','7z'];

    function fileExtension(path) {
        var match = /\.([a-z0-9]+)(?:$|[?#])/i.exec(path || '');
        return match ? match[1].toLowerCase() : '';
    }

    function fileName(path) {
        var parts = String(path || 'download').split(/[\\/]/);
        var name = parts[parts.length - 1].replace(/[\x00-\x1f\x7f]/g, '').trim();
        return name && name !== '.' && name !== '..' ? name.slice(-160) : 'download';
    }

    function sessionFromLocation() {
        var match = /\/sessions\/([^/?#]+)/.exec(location.pathname);
        if (!match) return '';
        try { return decodeURIComponent(match[1]); } catch (e) { return ''; }
    }

    function directFileTarget(target) {
        var element = target && target.closest ? target.closest('[data-file-path], [data-mention-path]') : null;
        if (!element || element.closest('.file-preview')) return null;
        var path = element.getAttribute('data-file-path') || element.getAttribute('data-mention-path') || '';
        if (!path || DIRECT_FILE_EXTENSIONS.indexOf(fileExtension(path)) < 0) return null;
        return {element: element, path: path};
    }

    function previewProps(preview) {
        if (!preview) return null;
        var app = document.querySelector('#app');
        if (!app || !app._vnode) return null;
        var visited = new Set();
        function walk(vnode) {
            if (!vnode || visited.has(vnode)) return null;
            visited.add(vnode);
            var props = vnode.component && vnode.component.props ? vnode.component.props : vnode.props;
            if (props && props.file && props.downloadUrl !== undefined && props.mediaUrl !== undefined) {
                return props;
            }
            if (vnode.component && vnode.component.subTree) {
                var found = walk(vnode.component.subTree);
                if (found) return found;
            }
            if (Array.isArray(vnode.children)) {
                for (var i = 0; i < vnode.children.length; i++) {
                    var child = walk(vnode.children[i]);
                    if (child) return child;
                }
            }
            return null;
        }
        var component = app._vnode.component;
        return walk(component && component.subTree ? component.subTree : app._vnode);
    }

    function sameFilePath(actual, expected) {
        if (!actual || !expected) return false;
        if (actual === expected) return true;
        return actual.endsWith('/' + expected) || expected.endsWith('/' + actual);
    }

    function restoreDirectPreview(ticket) {
        var panels = document.querySelectorAll('[data-ka01-hidden-load]');
        for (var i = 0; i < panels.length; i++) panels[i].removeAttribute('data-ka01-hidden-load');
        if (!ticket || location.href !== ticket.owner) {
            scheduleSpeechAnchor();
            return;
        }
        var back = filePreviewBack();
        if (back === true) history.back();
        else if (back) back.click();
        scheduleSpeechAnchor();
    }

    function failFileDownload(ticket, message) {
        if (ticket && ticket.cancelled) return;
        if (ticket && ticket.hidden) restoreDirectPreview(ticket);
        if (ticket) {
            ticket.done = true;
            ticket.cancelled = true;
        }
        directDownload = null;
        fileDownloadBusy = false;
        if (window.AndroidFileDownload && window.AndroidFileDownload.fail) {
            window.AndroidFileDownload.fail(message || '无法取得完整原文件');
        }
    }

    function bytesToBase64(bytes) {
        var binary = '';
        for (var offset = 0; offset < bytes.length; offset += 32768) {
            var chunk = bytes.subarray(offset, Math.min(offset + 32768, bytes.length));
            binary += String.fromCharCode.apply(null, chunk);
        }
        return btoa(binary);
    }

    function validFileBytes(base64, name, mime) {
        if ((mime || '').toLowerCase() === 'text/html') return false;
        var extension = fileExtension(name);
        var prefix = base64.slice(0, 16);
        if (extension === 'pdf') return prefix.startsWith('JVBERi0');
        if (['zip','docx','xlsx','pptx'].indexOf(extension) >= 0) return prefix.startsWith('UEsDB') || prefix.startsWith('UEsHC');
        if (['doc','xls','ppt'].indexOf(extension) >= 0) return prefix.startsWith('0M8R4');
        return true;
    }

    async function blobBase64(blob, name, mime) {
        if (!blob || blob.size <= 0 || blob.size > FILE_DOWNLOAD_MAX) return null;
        if ((blob.type || mime || '').toLowerCase() === 'text/html') return null;
        var bytes = new Uint8Array(await blob.arrayBuffer());
        if (bytes.length !== blob.size) return null;
        var base64 = bytesToBase64(bytes);
        return validFileBytes(base64, name, blob.type || mime) ? base64 : null;
    }

    async function deliverFile(ticket, props) {
        var file = props.file;
        var name = fileName(file.path || ticket.path);
        var mime = file.mime || '';
        var base64 = null;
        if (file.truncated) throw new Error('truncated');
        if (props.mediaUrl && /^(blob:|data:)/i.test(props.mediaUrl)) {
            var response = await fetch(props.mediaUrl);
            var blob = await response.blob();
            base64 = await blobBase64(blob, name, mime);
            mime = blob.type || mime;
        } else if (file.encoding === 'base64' && typeof file.content === 'string' && file.content.length > 0) {
            base64 = file.content;
        } else if (typeof file.content === 'string') {
            base64 = bytesToBase64(new TextEncoder().encode(file.content));
        }
        if (!base64 || base64.length > FILE_DOWNLOAD_MAX * 2 || !validFileBytes(base64, name, mime)) {
            throw new Error('invalid-file');
        }
        if (ticket.cancelled || !ticket.userGesture) throw new Error('not-user-gesture');
        if (window.top !== window.self || location.href !== ticket.owner) throw new Error('page-changed');
        var session = sessionFromLocation();
        if (!session || !window.AndroidFileDownload || !window.AndroidFileDownload.save) {
            throw new Error('save-unavailable');
        }
        ticket.native = true;
        window.AndroidFileDownload.save(ticket.id, session, name, mime, base64);
        if (ticket.hidden) restoreDirectPreview(ticket);
        directDownload = null;
    }

    function enhanceFileDownload() {
        var preview = filePreviewPage();
        if (!preview) return;
        var props = previewProps(preview);
        if (!props) return;
        if (directDownload) {
            var panel = preview.closest('.global-preview');
            if (panel) {
                panel.setAttribute('data-ka01-hidden-load', 'true');
                directDownload.hidden = true;
            }
            if (props.loading || directDownload.done || !props.file
                || !sameFilePath(props.file.path, directDownload.path)) return;
            var ticket = directDownload;
            ticket.done = true;
            deliverFile(ticket, props).catch(function () {
                failFileDownload(ticket, '无法取得完整原文件，未保存');
            });
            return;
        }
        var actions = preview.querySelector('.panel-file-head-actions');
        if (!actions || !props.file || props.loading) return;
        var button = actions.querySelector('[data-ka01-file-download]');
        if (!button) {
            button = document.createElement('button');
            button.type = 'button';
            button.setAttribute('data-ka01-file-download', 'true');
            button.setAttribute('aria-label', '下载原文件');
            button.textContent = '下载';
            actions.appendChild(button);
            button.addEventListener('click', function (event) {
                event.preventDefault();
                event.stopPropagation();
                if (fileDownloadBusy || !event.isTrusted || window.top !== window.self) return;
                fileDownloadBusy = true;
                var ticket = {id: ++fileDownloadSequence, path: props.file.path,
                    owner: location.href, hidden: false, done: false, userGesture: true};
                deliverFile(ticket, props).catch(function () {
                    failFileDownload(ticket, '无法取得完整原文件，未保存');
                });
                setTimeout(function () {
                    if (fileDownloadBusy && fileDownloadSequence === ticket.id && !ticket.native) {
                        failFileDownload(ticket, '文件读取超时，未保存');
                    }
                }, 20000);
            });
        }
        button.disabled = fileDownloadBusy;
    }

    function closeMediaPreview() {
        var preview = document.querySelector('[data-ka01-media-preview]');
        if (preview) preview.remove();
        scheduleSpeechAnchor();
    }

    function openMediaPreview(button) {
        var image = button.querySelector('img');
        var source = image && (image.currentSrc || image.src);
        if (!source) return false;
        closeMediaPreview();
        var preview = document.createElement('div');
        preview.setAttribute('data-ka01-media-preview', 'true');
        preview.setAttribute('role', 'dialog');
        preview.setAttribute('aria-modal', 'true');
        preview.setAttribute('aria-label', '图片预览');
        var enlarged = document.createElement('img');
        enlarged.src = source;
        enlarged.alt = image.alt || '附件图片';
        var close = document.createElement('button');
        close.type = 'button';
        close.setAttribute('aria-label', '关闭图片预览');
        close.textContent = '×';
        close.addEventListener('click', function (event) {
            event.preventDefault();
            event.stopPropagation();
            closeMediaPreview();
        });
        preview.addEventListener('click', function (event) {
            if (event.target === preview) closeMediaPreview();
        });
        preview.appendChild(enlarged);
        preview.appendChild(close);
        document.body.appendChild(preview);
        if (window.AndroidSpeechUI) window.AndroidSpeechUI.clear();
        return true;
    }

    var mediaGesture = null;
    document.addEventListener('pointerdown', function (event) {
        var item = event.target.closest && event.target.closest('.composer [data-media-att-id]');
        mediaGesture = item ? {x: event.clientX, y: event.clientY, moved: false} : null;
    }, {capture: true, passive: true});
    document.addEventListener('pointermove', function (event) {
        if (mediaGesture && Math.hypot(event.clientX - mediaGesture.x, event.clientY - mediaGesture.y) > 8) {
            mediaGesture.moved = true;
        }
    }, {capture: true, passive: true});

    document.addEventListener('click', function (event) {
        if (event.defaultPrevented || event.button !== 0) return;
        if (event.target.closest('.media-thumb-tool, .media-thumb-rm-slot, .media-thumb-mention-slot, .media-thumb-ordinal')) return;
        var item = event.target.closest && event.target.closest('.composer [data-media-att-id]');
        if (!item || item.classList.contains('is-dragging')) return;
        var button = item.querySelector('.media-thumb-btn');
        if (!button) return;
        var moved = mediaGesture && mediaGesture.moved;
        mediaGesture = null;
        if (moved) return;
        if (openMediaPreview(button)) {
            event.preventDefault();
            event.stopImmediatePropagation();
        }
    }, true);

    document.addEventListener('click', function (event) {
        if (allowOfficialFileClick) {
            allowOfficialFileClick = false;
            return;
        }
        if (event.defaultPrevented || event.button !== 0 || fileDownloadBusy
            || !event.isTrusted || window.top !== window.self) return;
        var target = directFileTarget(event.target);
        if (!target) return;
        event.preventDefault();
        event.stopImmediatePropagation();
        fileDownloadBusy = true;
        var ticket = {id: ++fileDownloadSequence, path: target.path,
            owner: location.href, hidden: false, done: false, userGesture: true};
        directDownload = ticket;
        allowOfficialFileClick = true;
        target.element.click();
        setTimeout(function () {
            if (directDownload === ticket && !ticket.native) {
                failFileDownload(ticket, '文件读取超时，未保存');
            }
        }, 20000);
    }, true);

    window.__ka01FileDownload = {
        finish: function (id) {
            if (id !== fileDownloadSequence) return;
            fileDownloadBusy = false;
            directDownload = null;
            var button = document.querySelector('[data-ka01-file-download]');
            if (button) button.disabled = false;
            scheduleSpeechAnchor();
        }
    };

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
            if (document.querySelector('[data-ka01-media-preview]')) {
                closeMediaPreview();
                return true;
            }
            var fileBack = filePreviewBack();
            if (fileBack) {
                if (fileBack === true) return "history";
                fileBack.click();
                return true;
            }
            if (modernConversation && visible(modernConversation)) {
                var chatBack = modernConversation.querySelector('.mch-back');
                if (chatBack) {
                    chatBack.click();
                    saved.returnToNavigator = false;
                    schedule();
                    return true;
                }
            }
            if (modernCover && visible(modernCover)) {
                var coverBack = modernCover.querySelector('.ms-cover-back');
                if (coverBack) {
                    var returnHome = modernAddReturnHome && modernAddCoverOpened;
                    modernAddReturnHome = false;
                    modernAddCoverOpened = false;
                    coverBack.click();
                    if (returnHome && modernShell) modernShowTab(modernShell, MODERN_SESSION_TAB_LABELS);
                    schedule();
                    return true;
                }
            }
            var settingsBack = officialSettingsBack();
            if (settingsBack) {
                settingsBack.click();
                schedule();
                return true;
            }
            if (current && current.hasAttribute('data-ka01-modern-home') && visible(current)) {
                var menu = current.querySelector('[data-ka01-modern-menu]');
                if (menu && !menu.hidden) {
                    closeModernMenu(current);
                    return true;
                }
                if (modernPane(current) !== 'sessions') {
                    return modernShowTab(current.closest('.ms-chrome'), MODERN_SESSION_TAB_LABELS);
                }
                if (current.hasAttribute('data-ka01-search-open')) {
                    setModernSearch(current, false);
                    return true;
                }
                return "home";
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
        var relevant = changes.some(function (c) {
            return c.attributeName !== 'style' || (c.target.closest
                && c.target.closest('.ms-chrome, .sheet-root, .ui-dialog__overlay, .topbar'));
        });
        if (!relevant) return;
        var dialog = findDialog();
        if (modernRoot()) {
            schedule();
            return;
        }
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
        attributeFilter: ["class", "hidden", "style", "aria-expanded", "aria-selected", "data-state", "data-status", "data-updated-at"]
    });
    window.addEventListener('resize', scheduleSpeechAnchor, {passive:true});
    document.addEventListener('scroll', scheduleSpeechAnchor, {capture:true, passive:true});
    if (window.visualViewport) {
        window.visualViewport.addEventListener('resize', scheduleSpeechAnchor, {passive:true});
        window.visualViewport.addEventListener('scroll', scheduleSpeechAnchor, {passive:true});
    }
    schedule();
})()
