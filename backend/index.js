require("dotenv").config({ path: ".env" });
const PORT = process.env.PORT || 3010;

const express = require("express");
const bodyParser = require("body-parser");
const cors = require("cors");
const cookieParser = require("cookie-parser");
const router = require("./routes/index");
const errorHandler = require("./middleware/errorHandlingMiddleware");
const { initSequelize } = require("./db");

const app = express();

console.log("db is ", process.env.DB_NAME);

app.use(
  cors({
    credentials: true,
    origin: process.env.CLIENT_URL,
  }),
);

app.use(bodyParser.json());
app.use(bodyParser.urlencoded({ extended: false }));
app.use(express.json());
app.use(cookieParser());

app.use("/", router);
app.use(errorHandler);

const start = async () => {
  try {
    const { sequelize, User } = await initSequelize();
    app.set("User", User);
    module.exports = { sequelize };
    await sequelize.authenticate();
    await sequelize.sync({ foreignKeyCheck: false });

    app.listen(PORT, () => {
      console.log(`App running on port ${PORT}.`);
    });
  } catch (e) {
    console.log(e);
    process.exit(1);
  }
};

start();
