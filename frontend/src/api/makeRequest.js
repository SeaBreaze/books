import axios from "axios";
import { server } from "../routes/serverLink";

const customAxios = axios.create({
  withCredentials: false,
  baseURL: server,
  timeout: 10000,
});

customAxios.interceptors.request.use((config) => {
  config.headers.Authorization = `Bearer ${localStorage.getItem("token")}`;
  return config;
});

const makeRequest = ({
  url = "/",
  method = "GET",
  params = {},
  data = {},
  headers = { "X-Requested-With": "XMLHttpRequest" },
}) => {
  return customAxios({
    url,
    method,
    headers,
    params,
    data,
  });
};

export default makeRequest;
