(function () {
    var result = { nickname: "", source: "" };

    function clean(value) {
        if (typeof value !== "string") {
            return "";
        }
        var text = value.replace(/\s+/g, " ").trim();
        return text.length > 0 && text.length <= 40 ? text : "";
    }

    var selectors = [
        '[class*="nickname" i]',
        '[class*="user-name" i]',
        '[class*="userName" i]',
        '[data-testid*="user" i]',
        'img[class*="avatar" i][alt]'
    ];
    for (var j = 0; j < selectors.length && !result.nickname; j++) {
        var nodes = [];
        try {
            nodes = document.querySelectorAll(selectors[j]);
        } catch (e) {
            continue;
        }
        for (var n = 0; n < nodes.length; n++) {
            var element = nodes[n];
            var text = clean(
                element.getAttribute && element.getAttribute("alt")
                    ? element.getAttribute("alt")
                    : element.textContent);
            if (text) {
                result.nickname = text;
                result.source = "dom:" + selectors[j];
                break;
            }
        }
    }
    return JSON.stringify(result);
})()
