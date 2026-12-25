const { DataTypes } = require("sequelize");

function createUser(sequelize) {
  return sequelize.define("user", {
    id: { type: DataTypes.UUID, primaryKey: true },
    email: { type: DataTypes.STRING, allowNull: false, unique: true },
    first_name: { type: DataTypes.STRING, allowNull: false },
    last_name: { type: DataTypes.STRING, allowNull: false },
    password_hash: { type: DataTypes.STRING, allowNull: false },
    password_salt: { type: DataTypes.STRING, allowNull: false },
    profile_open: { type: DataTypes.BOOLEAN, allowNull: false, defaultValue: false },
    consent_at: { type: DataTypes.DATE, allowNull: false },
    consent_version: { type: DataTypes.STRING, allowNull: false },
    yandex_id: { type: DataTypes.STRING, allowNull: true, unique: true },
  });
}

module.exports = { createUser };
