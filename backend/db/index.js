const { Sequelize } = require("sequelize");
const { setSequelize } = require("./connection");
const { createUser } = require("./models/user");

const {
  DB_HOST,
  DB_PORT,
  DB_USER,
  DB_PASSWORD,
  DB_NAME,
  DB_SSL = "false",
} = process.env;

async function initSequelize() {
  const sequelize = new Sequelize(DB_NAME, DB_USER, DB_PASSWORD, {
    host: DB_HOST,
    port: DB_PORT,
    dialect: "postgres",
    logging: false,
    define: {
      freezeTableName: true,
      underscored: true,
      timestamps: true,
    },
    dialectOptions:
      DB_SSL === "true" || DB_SSL === true
        ? { ssl: { rejectUnauthorized: false } }
        : {},
  });

  await sequelize.authenticate();
  console.log("Sequelize connected to database", DB_NAME);
  const User = createUser(sequelize);
  await sequelize.sync();
  setSequelize(sequelize);
  return { sequelize, User };
}

module.exports = { initSequelize };
