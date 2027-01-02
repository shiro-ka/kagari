window.stop();
location.replace(browser.runtime.getURL(`index.html#/login/callback/oauth${location.search}`));
