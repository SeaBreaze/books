let sequelize;

function setSequelize(value) {
  sequelize = value;
}

function getSequelize() {
  return sequelize;
}

module.exports = { setSequelize, getSequelize };
