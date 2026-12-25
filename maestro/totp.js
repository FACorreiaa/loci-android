// The code an authenticator app would show now for KEY: RFC 6238, SHA-1, six digits, 30 seconds.
function base32(text) {
  var alphabet = 'ABCDEFGHIJKLMNOPQRSTUVWXYZ234567';
  var bytes = [], buffer = 0, bits = 0;
  for (var i = 0; i < text.length; i++) {
    buffer = ((buffer << 5) | alphabet.indexOf(text.charAt(i))) & 0xffff;
    bits += 5;
    if (bits >= 8) {
      bits -= 8;
      bytes.push((buffer >> bits) & 0xff);
    }
  }
  return bytes;
}

function sha1(message) {
  var bytes = message.concat([0x80]);
  while (bytes.length % 64 !== 56) bytes.push(0);
  var length = message.length * 8;
  bytes.push(0, 0, 0, 0, (length >>> 24) & 0xff, (length >>> 16) & 0xff, (length >>> 8) & 0xff, length & 0xff);
  var h = [0x67452301, 0xefcdab89, 0x98badcfe, 0x10325476, 0xc3d2e1f0];
  function turn(x, n) { return (x << n) | (x >>> (32 - n)); }
  for (var start = 0; start < bytes.length; start += 64) {
    var w = [], i;
    for (i = 0; i < 16; i++) {
      var at = start + i * 4;
      w[i] = (bytes[at] << 24) | (bytes[at + 1] << 16) | (bytes[at + 2] << 8) | bytes[at + 3];
    }
    for (i = 16; i < 80; i++) w[i] = turn(w[i - 3] ^ w[i - 8] ^ w[i - 14] ^ w[i - 16], 1);
    var a = h[0], b = h[1], c = h[2], d = h[3], e = h[4];
    for (i = 0; i < 80; i++) {
      var f, k;
      if (i < 20) { f = (b & c) | (~b & d); k = 0x5a827999; }
      else if (i < 40) { f = b ^ c ^ d; k = 0x6ed9eba1; }
      else if (i < 60) { f = (b & c) | (b & d) | (c & d); k = 0x8f1bbcdc; }
      else { f = b ^ c ^ d; k = 0xca62c1d6; }
      var next = (turn(a, 5) + f + e + k + w[i]) | 0;
      e = d; d = c; c = turn(b, 30); b = a; a = next;
    }
    h = [(h[0] + a) | 0, (h[1] + b) | 0, (h[2] + c) | 0, (h[3] + d) | 0, (h[4] + e) | 0];
  }
  var digest = [];
  for (var j = 0; j < 5; j++) for (var s = 24; s >= 0; s -= 8) digest.push((h[j] >>> s) & 0xff);
  return digest;
}

function totp(key, seconds) {
  var padded = base32(key);
  while (padded.length < 64) padded.push(0);
  var step = Math.floor(seconds / 30), counter = [0, 0, 0, 0];
  for (var s = 24; s >= 0; s -= 8) counter.push((step >>> s) & 0xff);
  var inner = sha1(padded.map(function (x) { return x ^ 0x36; }).concat(counter));
  var mac = sha1(padded.map(function (x) { return x ^ 0x5c; }).concat(inner));
  var from = mac[19] & 0xf;
  var number = ((mac[from] & 0x7f) << 24) | (mac[from + 1] << 16) | (mac[from + 2] << 8) | mac[from + 3];
  return ('000000' + (number % 1000000)).slice(-6);
}

output.code = totp(KEY, Date.now() / 1000);
