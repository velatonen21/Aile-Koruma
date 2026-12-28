const jwt = require("jsonwebtoken");

const JWT_SECRET = process.env.JWT_SECRET;

/**
 * Authorization: Bearer <token> header'ini dogrular.
 * Token icinde { familyId, role: "parent"|"child", deviceId? } bulunur.
 */
function requireAuth(roles = []) {
  return (req, res, next) => {
    const header = req.headers.authorization || "";
    const token = header.startsWith("Bearer ") ? header.slice(7) : null;
    if (!token) {
      return res.status(401).json({ error: "token_missing" });
    }
    try {
      const payload = jwt.verify(token, JWT_SECRET);
      if (roles.length && !roles.includes(payload.role)) {
        return res.status(403).json({ error: "forbidden_role" });
      }
      req.auth = payload;
      next();
    } catch (err) {
      return res.status(401).json({ error: "token_invalid" });
    }
  };
}

function signToken(payload, expiresIn = "365d") {
  // Cihaz tokenlari uzun omurlu: cocuk cihazi her ay tekrar giris yapmak zorunda kalmamali.
  return jwt.sign(payload, JWT_SECRET, { expiresIn });
}

module.exports = { requireAuth, signToken };
