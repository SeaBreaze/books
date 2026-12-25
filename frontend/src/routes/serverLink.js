export const server = process.env.REACT_APP_SERVER_URL || "http://localhost:3010";
export const APK_URL = "https://github.com/SeaBreaze/books/raw/main/releases/home-library.apk";
export const LEGAL_GITHUB = {
  privacy: "https://raw.githubusercontent.com/SeaBreaze/books/main/docs/privacy.md",
  consent: "https://raw.githubusercontent.com/SeaBreaze/books/main/docs/consent.md",
};

export const SERVER_URLS = {
  AUTH: {
    LOGIN: "/auth/login",
    REGISTER: "/auth/register",
    ME: "/auth/me",
    YANDEX: "/auth/yandex",
    YANDEX_COMPLETE: "/auth/yandex/complete",
  },
};
