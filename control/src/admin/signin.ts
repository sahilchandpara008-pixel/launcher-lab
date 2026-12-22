export function loginPage(logout=false,invalid=false) {
  const title=logout ? "Sign out?" : "Welcome back";
  return new Response(`<!doctype html>
<html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<meta name="robots" content="noindex,nofollow"><title>ReelHome · Administration</title>
<link rel="icon" href="/panel-icon.png">
<style>
*{box-sizing:border-box}body{margin:0;background:radial-gradient(ellipse at 15% 0,#39202c,transparent 53%),radial-gradient(ellipse at 100% 95%,#1e2542,transparent 55%),#0c0d14;color:#faf9fa;display:grid;place-items:center;min-height:100svh;padding:20px;font:16px/1.5 system-ui,sans-serif;color-scheme:dark}
main{width:min(420px,100%);padding:clamp(24px,5vw,40px);background:#151620;border:1px solid #333441;border-radius:24px;box-shadow:0 26px 80px #0005}
header{display:flex;align-items:center;gap:12px;font-size:21px;letter-spacing:-.6px;font-weight:750}img{border-radius:13px}small{margin-left:auto;font:600 11px system-ui;letter-spacing:1.8px;color:#ffa89e}
h1{font-size:30px;letter-spacing:-1px;line-height:1.2;margin:34px 0 8px}p{margin:0 0 26px;color:#bdbdcf;font-size:14px}
label{display:block;font-weight:550;margin-top:18px;font-size:14px}input,button{width:100%;padding:14px 15px;font:inherit;border-radius:12px;border:1px solid #3c3c50}
input{margin-top:7px;background:#0f1019;color:white;font-size:16px}button{margin-top:26px;cursor:pointer;background:#ff8a7c;border:0;color:#261217;font-weight:750}button:hover{background:#ffa499}:focus-visible{outline:3px solid #ffb7ac;outline-offset:2px}
[role=alert]{color:#ffab9f;margin:12px 0 0}a{display:block;color:#ddd;text-align:center;margin-top:16px}
</style></head><body><main><header><img alt="" src="/panel-icon.png" width="44" height="44">ReelHome<small>ADMIN</small></header>
<h1>${title}</h1>${logout ? '<form method="post" action="/logout"><button>Sign out</button><a href="/">Stay signed in</a></form>' :
'<p>Sign in to manage ReelHome.</p><form action="/login" method="post"><label>Email address<input name="email" type="email" autocomplete="username" maxlength="254" required></label><label>Password<input name="password" type="password" autocomplete="current-password" maxlength="128" required></label>'+
(invalid?'<p role="alert">Check your email and password and try again.</p>':'')+'<button>Sign in</button></form>'}
</main></body></html>`,{status:invalid?401:200,headers:{"content-type":"text/html; charset=utf-8","cache-control":"no-store"}});
}
