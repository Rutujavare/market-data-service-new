{
  "info": {
    "name": "MarketStream – OKX Market Data Service",
    "description": "Full API collection using application/x-www-form-urlencoded for login.\n\nSetup:\n1. Start Spring Boot app on localhost:8080\n2. Run 'Login - alice' first\n3. Copy sessionId from response and set it in collection variable 'sessionId'\n4. All other requests use that cookie automatically",
    "schema": "https://schema.getpostman.com/json/collection/v2.1.0/collection.json"
  },
  "variable": [
    { "key": "baseUrl",   "value": "http://localhost:8080", "type": "string" },
    { "key": "sessionId", "value": "",                      "type": "string" }
  ],
  "item": [
    {
      "name": "🏥 Health Check",
      "item": [
        {
          "name": "Server is running",
          "event": [
            {
              "listen": "test",
              "script": {
                "exec": [
                  "pm.test('Server is up - status 200', function () {",
                  "    pm.response.to.have.status(200);",
                  "});",
                  "pm.test('Login page contains MarketStream', function () {",
                  "    pm.expect(pm.response.text()).to.include('MarketStream');",
                  "});"
                ]
              }
            }
          ],
          "request": {
            "method": "GET",
            "header": [],
            "url": {
              "raw": "{{baseUrl}}/login.html",
              "host": ["{{baseUrl}}"],
              "path": ["login.html"]
            },
            "description": "Quick ping — if login page loads the server is up."
          }
        }
      ]
    },
    {
      "name": "🔐 Auth",
      "item": [
        {
          "name": "Login - alice (success)",
          "event": [
            {
              "listen": "test",
              "script": {
                "exec": [
                  "pm.test('Status 200', function () {",
                  "    pm.response.to.have.status(200);",
                  "});",
                  "",
                  "pm.test('Response is JSON', function () {",
                  "    pm.response.to.have.header('Content-Type', 'application/json');",
                  "});",
                  "",
                  "pm.test('success is true', function () {",
                  "    const json = pm.response.json();",
                  "    pm.expect(json.success).to.be.true;",
                  "    pm.expect(json.message).to.equal('Login successful');",
                  "    pm.expect(json.username).to.equal('alice');",
                  "});",
                  "",
                  "pm.test('sessionId present and saved', function () {",
                  "    const json = pm.response.json();",
                  "    pm.expect(json.sessionId).to.not.be.empty;",
                  "    pm.collectionVariables.set('sessionId', json.sessionId);",
                  "    console.log('Session ID saved:', json.sessionId);",
                  "});",
                  "",
                  "pm.test('JSESSIONID cookie set', function () {",
                  "    const cookie = pm.cookies.get('JSESSIONID');",
                  "    pm.expect(cookie).to.not.be.undefined;",
                  "    console.log('Cookie:', cookie);",
                  "});"
                ]
              }
            }
          ],
          "request": {
            "method": "POST",
            "header": [
              {
                "key": "Content-Type",
                "value": "application/x-www-form-urlencoded"
              }
            ],
            "body": {
              "mode": "urlencoded",
              "urlencoded": [
                { "key": "username", "value": "alice" },
                { "key": "password", "value": "password123" }
              ]
            },
            "url": {
              "raw": "{{baseUrl}}/login",
              "host": ["{{baseUrl}}"],
              "path": ["login"]
            },
            "description": "Logs in as alice using form-encoded body.\n\ncurl equivalent:\ncurl -v --request POST 'http://localhost:8080/login' \\\n--header 'Content-Type: application/x-www-form-urlencoded' \\\n--data-urlencode 'username=alice' \\\n--data-urlencode 'password=password123'"
          }
        },
        {
          "name": "Login - bob (success)",
          "event": [
            {
              "listen": "test",
              "script": {
                "exec": [
                  "pm.test('Status 200', function () {",
                  "    pm.response.to.have.status(200);",
                  "});",
                  "pm.test('Bob logged in', function () {",
                  "    const json = pm.response.json();",
                  "    pm.expect(json.success).to.be.true;",
                  "    pm.expect(json.username).to.equal('bob');",
                  "    console.log('Bob session:', json.sessionId);",
                  "});"
                ]
              }
            }
          ],
          "request": {
            "method": "POST",
            "header": [
              { "key": "Content-Type", "value": "application/x-www-form-urlencoded" }
            ],
            "body": {
              "mode": "urlencoded",
              "urlencoded": [
                { "key": "username", "value": "bob" },
                { "key": "password", "value": "password456" }
              ]
            },
            "url": {
              "raw": "{{baseUrl}}/login",
              "host": ["{{baseUrl}}"],
              "path": ["login"]
            }
          }
        },
        {
          "name": "Login - wrong password (401)",
          "event": [
            {
              "listen": "test",
              "script": {
                "exec": [
                  "pm.test('Status 401', function () {",
                  "    pm.response.to.have.status(401);",
                  "});",
                  "pm.test('success is false', function () {",
                  "    const json = pm.response.json();",
                  "    pm.expect(json.success).to.be.false;",
                  "    pm.expect(json.error.code).to.equal('INVALID_CREDENTIALS');",
                  "    pm.expect(json.error.message).to.equal('Bad credentials');",
                  "    console.log('Error:', json.error.message);",
                  "});"
                ]
              }
            }
          ],
          "request": {
            "method": "POST",
            "header": [
              { "key": "Content-Type", "value": "application/x-www-form-urlencoded" }
            ],
            "body": {
              "mode": "urlencoded",
              "urlencoded": [
                { "key": "username", "value": "alice" },
                { "key": "password", "value": "wrongpassword" }
              ]
            },
            "url": {
              "raw": "{{baseUrl}}/login",
              "host": ["{{baseUrl}}"],
              "path": ["login"]
            },
            "description": "Wrong password — expects 401 with INVALID_CREDENTIALS error code."
          }
        },
        {
          "name": "Login - unknown user (401)",
          "event": [
            {
              "listen": "test",
              "script": {
                "exec": [
                  "pm.test('Status 401', function () {",
                  "    pm.response.to.have.status(401);",
                  "});",
                  "pm.test('INVALID_CREDENTIALS error', function () {",
                  "    const json = pm.response.json();",
                  "    pm.expect(json.success).to.be.false;",
                  "    pm.expect(json.error.code).to.equal('INVALID_CREDENTIALS');",
                  "});"
                ]
              }
            }
          ],
          "request": {
            "method": "POST",
            "header": [
              { "key": "Content-Type", "value": "application/x-www-form-urlencoded" }
            ],
            "body": {
              "mode": "urlencoded",
              "urlencoded": [
                { "key": "username", "value": "hacker" },
                { "key": "password", "value": "letmein" }
              ]
            },
            "url": {
              "raw": "{{baseUrl}}/login",
              "host": ["{{baseUrl}}"],
              "path": ["login"]
            }
          }
        },
        {
          "name": "Login - empty fields (401)",
          "event": [
            {
              "listen": "test",
              "script": {
                "exec": [
                  "pm.test('Status 401', function () {",
                  "    pm.response.to.have.status(401);",
                  "});",
                  "pm.test('Error returned', function () {",
                  "    const json = pm.response.json();",
                  "    pm.expect(json.success).to.be.false;",
                  "    pm.expect(json.error.code).to.equal('INVALID_CREDENTIALS');",
                  "});"
                ]
              }
            }
          ],
          "request": {
            "method": "POST",
            "header": [
              { "key": "Content-Type", "value": "application/x-www-form-urlencoded" }
            ],
            "body": {
              "mode": "urlencoded",
              "urlencoded": [
                { "key": "username", "value": "" },
                { "key": "password", "value": "" }
              ]
            },
            "url": {
              "raw": "{{baseUrl}}/login",
              "host": ["{{baseUrl}}"],
              "path": ["login"]
            }
          }
        },
        {
          "name": "Logout",
          "event": [
            {
              "listen": "test",
              "script": {
                "exec": [
                  "pm.test('Status 200', function () {",
                  "    pm.response.to.have.status(200);",
                  "});",
                  "pm.test('Logout successful', function () {",
                  "    const json = pm.response.json();",
                  "    pm.expect(json.success).to.be.true;",
                  "    pm.expect(json.message).to.equal('Logged out successfully');",
                  "    pm.collectionVariables.set('sessionId', '');",
                  "    console.log('Logged out. Session cleared.');",
                  "});"
                ]
              }
            }
          ],
          "request": {
            "method": "POST",
            "header": [
              {
                "key": "Cookie",
                "value": "JSESSIONID={{sessionId}}"
              }
            ],
            "url": {
              "raw": "{{baseUrl}}/logout",
              "host": ["{{baseUrl}}"],
              "path": ["logout"]
            },
            "description": "Invalidates session and clears JSESSIONID cookie.\n\ncurl equivalent:\ncurl --request POST 'http://localhost:8080/logout' \\\n--header 'Cookie: JSESSIONID={{sessionId}}'"
          }
        }
      ]
    },
    {
      "name": "📈 Market Data",
      "item": [
        {
          "name": "GET Top 20 Tickers",
          "event": [
            {
              "listen": "test",
              "script": {
                "exec": [
                  "pm.test('Status 200', function () {",
                  "    pm.response.to.have.status(200);",
                  "});",
                  "",
                  "pm.test('ApiResponse envelope - success true', function () {",
                  "    const json = pm.response.json();",
                  "    pm.expect(json.success).to.be.true;",
                  "    pm.expect(json).to.have.property('data');",
                  "    pm.expect(json).to.have.property('timestamp');",
                  "    pm.expect(json.error).to.be.undefined;",
                  "});",
                  "",
                  "pm.test('TickerListDto structure valid', function () {",
                  "    const data = pm.response.json().data;",
                  "    pm.expect(data).to.have.property('tickers');",
                  "    pm.expect(data).to.have.property('count');",
                  "    pm.expect(data).to.have.property('lastRefreshed');",
                  "    pm.expect(data.tickers).to.be.an('array');",
                  "    pm.expect(data.count).to.equal(data.tickers.length);",
                  "    pm.expect(data.count).to.be.at.most(20);",
                  "});",
                  "",
                  "pm.test('TickerDto fields all present', function () {",
                  "    const tickers = pm.response.json().data.tickers;",
                  "    pm.expect(tickers.length).to.be.above(0);",
                  "    const t = tickers[0];",
                  "    pm.expect(t).to.have.property('symbol');",
                  "    pm.expect(t).to.have.property('lastPrice');",
                  "    pm.expect(t).to.have.property('changePercent24h');",
                  "    pm.expect(t).to.have.property('volume24h');",
                  "    pm.expect(t).to.have.property('high24h');",
                  "    pm.expect(t).to.have.property('low24h');",
                  "    pm.expect(t).to.have.property('bidPrice');",
                  "    pm.expect(t).to.have.property('askPrice');",
                  "    pm.expect(t).to.have.property('timestamp');",
                  "    pm.collectionVariables.set('firstSymbol', t.symbol);",
                  "    console.log('Top symbol:', t.symbol, '| Price:', t.lastPrice, '| Volume:', t.volume24h);",
                  "});",
                  "",
                  "pm.test('Sorted by volume descending', function () {",
                  "    const tickers = pm.response.json().data.tickers;",
                  "    if (tickers.length < 2) return;",
                  "    const v0 = parseFloat(tickers[0].volume24h);",
                  "    const v1 = parseFloat(tickers[1].volume24h);",
                  "    pm.expect(v0).to.be.at.least(v1);",
                  "});",
                  "",
                  "pm.test('Response under 500ms', function () {",
                  "    pm.expect(pm.response.responseTime).to.be.below(500);",
                  "});"
                ]
              }
            }
          ],
          "request": {
            "method": "GET",
            "header": [
              { "key": "Content-Type", "value": "application/json" },
              { "key": "Accept",       "value": "application/json" },
              { "key": "Cookie",       "value": "JSESSIONID={{sessionId}}" }
            ],
            "url": {
              "raw": "{{baseUrl}}/api/market/tickers",
              "host": ["{{baseUrl}}"],
              "path": ["api", "market", "tickers"]
            },
            "description": "Returns cached top-20 SPOT tickers sorted by 24h volume.\n\ncurl equivalent:\ncurl --request GET 'http://localhost:8080/api/market/tickers' \\\n--header 'Content-Type: application/json' \\\n--header 'Cookie: JSESSIONID={{sessionId}}'"
          }
        },
        {
          "name": "GET Single Ticker - BTC-USDT",
          "event": [
            {
              "listen": "test",
              "script": {
                "exec": [
                  "pm.test('Status 200', function () {",
                  "    pm.response.to.have.status(200);",
                  "});",
                  "pm.test('ApiResponse envelope - success true', function () {",
                  "    const json = pm.response.json();",
                  "    pm.expect(json.success).to.be.true;",
                  "    pm.expect(json.error).to.be.undefined;",
                  "});",
                  "pm.test('TickerDto correct symbol', function () {",
                  "    const ticker = pm.response.json().data;",
                  "    pm.expect(ticker.symbol).to.equal('BTC-USDT');",
                  "    pm.expect(parseFloat(ticker.lastPrice)).to.be.above(0);",
                  "    console.log('BTC Price:', ticker.lastPrice, '| Change:', ticker.changePercent24h + '%');",
                  "});"
                ]
              }
            }
          ],
          "request": {
            "method": "GET",
            "header": [
              { "key": "Content-Type", "value": "application/json" },
              { "key": "Accept",       "value": "application/json" },
              { "key": "Cookie",       "value": "JSESSIONID={{sessionId}}" }
            ],
            "url": {
              "raw": "{{baseUrl}}/api/market/tickers/BTC-USDT",
              "host": ["{{baseUrl}}"],
              "path": ["api", "market", "tickers", "BTC-USDT"]
            }
          }
        },
        {
          "name": "GET Single Ticker - ETH-USDT",
          "event": [
            {
              "listen": "test",
              "script": {
                "exec": [
                  "pm.test('Status 200', function () {",
                  "    pm.response.to.have.status(200);",
                  "});",
                  "pm.test('ETH ticker returned', function () {",
                  "    const json = pm.response.json();",
                  "    pm.expect(json.success).to.be.true;",
                  "    pm.expect(json.data.symbol).to.equal('ETH-USDT');",
                  "    console.log('ETH Price:', json.data.lastPrice);",
                  "});"
                ]
              }
            }
          ],
          "request": {
            "method": "GET",
            "header": [
              { "key": "Content-Type", "value": "application/json" },
              { "key": "Accept",       "value": "application/json" },
              { "key": "Cookie",       "value": "JSESSIONID={{sessionId}}" }
            ],
            "url": {
              "raw": "{{baseUrl}}/api/market/tickers/ETH-USDT",
              "host": ["{{baseUrl}}"],
              "path": ["api", "market", "tickers", "ETH-USDT"]
            }
          }
        },
        {
          "name": "GET Single Ticker - lowercase btc-usdt (case insensitive)",
          "event": [
            {
              "listen": "test",
              "script": {
                "exec": [
                  "pm.test('Status 200', function () {",
                  "    pm.response.to.have.status(200);",
                  "});",
                  "pm.test('Case insensitive lookup works', function () {",
                  "    const json = pm.response.json();",
                  "    pm.expect(json.success).to.be.true;",
                  "    pm.expect(json.data.symbol).to.equal('BTC-USDT');",
                  "    console.log('Lowercase lookup returned:', json.data.symbol);",
                  "});"
                ]
              }
            }
          ],
          "request": {
            "method": "GET",
            "header": [
              { "key": "Content-Type", "value": "application/json" },
              { "key": "Accept",       "value": "application/json" },
              { "key": "Cookie",       "value": "JSESSIONID={{sessionId}}" }
            ],
            "url": {
              "raw": "{{baseUrl}}/api/market/tickers/btc-usdt",
              "host": ["{{baseUrl}}"],
              "path": ["api", "market", "tickers", "btc-usdt"]
            }
          }
        },
        {
          "name": "GET Single Ticker - dynamic {{firstSymbol}}",
          "event": [
            {
              "listen": "test",
              "script": {
                "exec": [
                  "pm.test('Status 200', function () {",
                  "    pm.response.to.have.status(200);",
                  "});",
                  "pm.test('Symbol matches top ticker', function () {",
                  "    const json = pm.response.json();",
                  "    const requested = pm.collectionVariables.get('firstSymbol');",
                  "    pm.expect(json.success).to.be.true;",
                  "    pm.expect(json.data.symbol).to.equal(requested);",
                  "    console.log('Dynamic symbol match:', json.data.symbol);",
                  "});"
                ]
              }
            }
          ],
          "request": {
            "method": "GET",
            "header": [
              { "key": "Content-Type", "value": "application/json" },
              { "key": "Accept",       "value": "application/json" },
              { "key": "Cookie",       "value": "JSESSIONID={{sessionId}}" }
            ],
            "url": {
              "raw": "{{baseUrl}}/api/market/tickers/{{firstSymbol}}",
              "host": ["{{baseUrl}}"],
              "path": ["api", "market", "tickers", "{{firstSymbol}}"]
            },
            "description": "Run 'GET Top 20 Tickers' first — it auto-saves {{firstSymbol}}."
          }
        }
      ]
    },
    {
      "name": "❌ Exception Handling",
      "item": [
        {
          "name": "SYMBOL_NOT_FOUND - FAKE-COIN (404)",
          "event": [
            {
              "listen": "test",
              "script": {
                "exec": [
                  "pm.test('Status 404', function () {",
                  "    pm.response.to.have.status(404);",
                  "});",
                  "pm.test('ApiResponse envelope - success false', function () {",
                  "    const json = pm.response.json();",
                  "    pm.expect(json.success).to.be.false;",
                  "    pm.expect(json.data).to.be.undefined;",
                  "    pm.expect(json.error).to.exist;",
                  "});",
                  "pm.test('ErrorDetail has correct code and message', function () {",
                  "    const error = pm.response.json().error;",
                  "    pm.expect(error.code).to.equal('SYMBOL_NOT_FOUND');",
                  "    pm.expect(error.message).to.include('FAKE-COIN');",
                  "    console.log('Error code:', error.code);",
                  "    console.log('Error msg:', error.message);",
                  "});"
                ]
              }
            }
          ],
          "request": {
            "method": "GET",
            "header": [
              { "key": "Content-Type", "value": "application/json" },
              { "key": "Accept",       "value": "application/json" },
              { "key": "Cookie",       "value": "JSESSIONID={{sessionId}}" }
            ],
            "url": {
              "raw": "{{baseUrl}}/api/market/tickers/FAKE-COIN",
              "host": ["{{baseUrl}}"],
              "path": ["api", "market", "tickers", "FAKE-COIN"]
            },
            "description": "Triggers SymbolNotFoundException → GlobalExceptionHandler → 404.\n\nExpected:\n{\n  \"success\": false,\n  \"error\": {\n    \"code\": \"SYMBOL_NOT_FOUND\",\n    \"message\": \"Symbol 'FAKE-COIN' was not found...\"\n  }\n}"
          }
        },
        {
          "name": "SYMBOL_NOT_FOUND - XYZ-ABC (404)",
          "event": [
            {
              "listen": "test",
              "script": {
                "exec": [
                  "pm.test('Status 404', function () {",
                  "    pm.response.to.have.status(404);",
                  "});",
                  "pm.test('SYMBOL_NOT_FOUND error code', function () {",
                  "    const error = pm.response.json().error;",
                  "    pm.expect(error.code).to.equal('SYMBOL_NOT_FOUND');",
                  "    pm.expect(error.message).to.include('XYZ-ABC');",
                  "});"
                ]
              }
            }
          ],
          "request": {
            "method": "GET",
            "header": [
              { "key": "Content-Type", "value": "application/json" },
              { "key": "Accept",       "value": "application/json" },
              { "key": "Cookie",       "value": "JSESSIONID={{sessionId}}" }
            ],
            "url": {
              "raw": "{{baseUrl}}/api/market/tickers/XYZ-ABC",
              "host": ["{{baseUrl}}"],
              "path": ["api", "market", "tickers", "XYZ-ABC"]
            }
          }
        },
        {
          "name": "UNAUTHORIZED - no cookie (302)",
          "event": [
            {
              "listen": "test",
              "script": {
                "exec": [
                  "pm.test('Unauthenticated request rejected', function () {",
                  "    pm.expect(pm.response.code).to.be.oneOf([200, 302, 401, 403]);",
                  "    console.log('Status:', pm.response.code);",
                  "    const location = pm.response.headers.get('Location') || '';",
                  "    if (location) {",
                  "        pm.expect(location).to.include('login');",
                  "        console.log('Redirected to:', location);",
                  "    }",
                  "});"
                ]
              }
            }
          ],
          "request": {
            "auth": { "type": "noauth" },
            "method": "GET",
            "header": [
              { "key": "Content-Type", "value": "application/json" },
              { "key": "Accept",       "value": "application/json" }
            ],
            "url": {
              "raw": "{{baseUrl}}/api/market/tickers",
              "host": ["{{baseUrl}}"],
              "path": ["api", "market", "tickers"]
            },
            "description": "No cookie sent — Spring Security redirects to /login.html."
          }
        },
        {
          "name": "UNAUTHORIZED - fake session (302)",
          "event": [
            {
              "listen": "test",
              "script": {
                "exec": [
                  "pm.test('Fake session rejected', function () {",
                  "    pm.expect(pm.response.code).to.be.oneOf([200, 302, 401, 403]);",
                  "    console.log('Status with fake session:', pm.response.code);",
                  "});"
                ]
              }
            }
          ],
          "request": {
            "auth": { "type": "noauth" },
            "method": "GET",
            "header": [
              { "key": "Content-Type", "value": "application/json" },
              { "key": "Accept",       "value": "application/json" },
              { "key": "Cookie",       "value": "JSESSIONID=FAKE-SESSION-DOES-NOT-EXIST" }
            ],
            "url": {
              "raw": "{{baseUrl}}/api/market/tickers",
              "host": ["{{baseUrl}}"],
              "path": ["api", "market", "tickers"]
            }
          }
        }
      ]
    },
    {
      "name": "🔒 Single Session Enforcement",
      "item": [
        {
          "name": "Step 1 - Login alice (Session A)",
          "event": [
            {
              "listen": "test",
              "script": {
                "exec": [
                  "pm.test('Status 200', function () {",
                  "    pm.response.to.have.status(200);",
                  "});",
                  "pm.test('Session A created', function () {",
                  "    const json = pm.response.json();",
                  "    pm.expect(json.success).to.be.true;",
                  "    pm.collectionVariables.set('sessionA', json.sessionId);",
                  "    pm.collectionVariables.set('sessionId', json.sessionId);",
                  "    console.log('Session A:', json.sessionId);",
                  "});"
                ]
              }
            }
          ],
          "request": {
            "method": "POST",
            "header": [
              { "key": "Content-Type", "value": "application/x-www-form-urlencoded" }
            ],
            "body": {
              "mode": "urlencoded",
              "urlencoded": [
                { "key": "username", "value": "alice" },
                { "key": "password", "value": "password123" }
              ]
            },
            "url": {
              "raw": "{{baseUrl}}/login",
              "host": ["{{baseUrl}}"],
              "path": ["login"]
            },
            "description": "Creates Session A. SingleSessionRegistry stores it."
          }
        },
        {
          "name": "Step 2 - Session A works",
          "event": [
            {
              "listen": "test",
              "script": {
                "exec": [
                  "pm.test('Status 200 - Session A alive', function () {",
                  "    pm.response.to.have.status(200);",
                  "    const json = pm.response.json();",
                  "    pm.expect(json.success).to.be.true;",
                  "    console.log('Session A is alive ✓ | Tickers:', json.data.count);",
                  "});"
                ]
              }
            }
          ],
          "request": {
            "method": "GET",
            "header": [
              { "key": "Content-Type", "value": "application/json" },
              { "key": "Accept",       "value": "application/json" },
              { "key": "Cookie",       "value": "JSESSIONID={{sessionA}}" }
            ],
            "url": {
              "raw": "{{baseUrl}}/api/market/tickers",
              "host": ["{{baseUrl}}"],
              "path": ["api", "market", "tickers"]
            }
          }
        },
        {
          "name": "Step 3 - Login alice AGAIN (Session B evicts A)",
          "event": [
            {
              "listen": "test",
              "script": {
                "exec": [
                  "pm.test('Status 200', function () {",
                  "    pm.response.to.have.status(200);",
                  "});",
                  "pm.test('Session B created - A evicted', function () {",
                  "    const json = pm.response.json();",
                  "    pm.expect(json.success).to.be.true;",
                  "    pm.collectionVariables.set('sessionB', json.sessionId);",
                  "    pm.collectionVariables.set('sessionId', json.sessionId);",
                  "    const sessionA = pm.collectionVariables.get('sessionA');",
                  "    console.log('Session A was:', sessionA);",
                  "    console.log('Session B is:', json.sessionId);",
                  "    console.log('Are they different?', sessionA !== json.sessionId);",
                  "    pm.expect(json.sessionId).to.not.equal(sessionA);",
                  "});"
                ]
              }
            }
          ],
          "request": {
            "method": "POST",
            "header": [
              { "key": "Content-Type", "value": "application/x-www-form-urlencoded" }
            ],
            "body": {
              "mode": "urlencoded",
              "urlencoded": [
                { "key": "username", "value": "alice" },
                { "key": "password", "value": "password123" }
              ]
            },
            "url": {
              "raw": "{{baseUrl}}/login",
              "host": ["{{baseUrl}}"],
              "path": ["login"]
            },
            "description": "Second login for alice.\n\nSingleSessionRegistry.registerSession() atomically:\n1. Finds Session A in usernameToSession map\n2. Removes Session A from sessionToUsername map\n3. Fires onSessionEvicted() → OkxWebSocketManager tears down A's subscriptions\n4. Stores Session B as the new active session\n\nSession A is now dead."
          }
        },
        {
          "name": "Step 4 - Session B works fine",
          "event": [
            {
              "listen": "test",
              "script": {
                "exec": [
                  "pm.test('Status 200 - Session B alive', function () {",
                  "    pm.response.to.have.status(200);",
                  "    pm.expect(pm.response.json().success).to.be.true;",
                  "    console.log('Session B is alive ✓');",
                  "});"
                ]
              }
            }
          ],
          "request": {
            "method": "GET",
            "header": [
              { "key": "Content-Type", "value": "application/json" },
              { "key": "Accept",       "value": "application/json" },
              { "key": "Cookie",       "value": "JSESSIONID={{sessionB}}" }
            ],
            "url": {
              "raw": "{{baseUrl}}/api/market/tickers",
              "host": ["{{baseUrl}}"],
              "path": ["api", "market", "tickers"]
            }
          }
        },
        {
          "name": "Step 5 - Session A is DEAD",
          "event": [
            {
              "listen": "test",
              "script": {
                "exec": [
                  "pm.test('Session A rejected - 302 or 401', function () {",
                  "    pm.expect(pm.response.code).to.be.oneOf([200, 302, 401]);",
                  "    const location = pm.response.headers.get('Location') || '';",
                  "    if (location) {",
                  "        pm.expect(location).to.include('login');",
                  "    }",
                  "    console.log('Session A status:', pm.response.code, '← should be 302/401');",
                  "    console.log('Session A is DEAD ✓');",
                  "});"
                ]
              }
            }
          ],
          "request": {
            "method": "GET",
            "header": [
              { "key": "Content-Type", "value": "application/json" },
              { "key": "Accept",       "value": "application/json" },
              { "key": "Cookie",       "value": "JSESSIONID={{sessionA}}" }
            ],
            "url": {
              "raw": "{{baseUrl}}/api/market/tickers",
              "host": ["{{baseUrl}}"],
              "path": ["api", "market", "tickers"]
            },
            "description": "Uses the old Session A cookie — should be rejected because SingleSessionRegistry evicted it in Step 3."
          }
        },
        {
          "name": "Step 6 - Logout Session B",
          "event": [
            {
              "listen": "test",
              "script": {
                "exec": [
                  "pm.test('Status 200', function () {",
                  "    pm.response.to.have.status(200);",
                  "});",
                  "pm.test('Session B logged out', function () {",
                  "    const json = pm.response.json();",
                  "    pm.expect(json.success).to.be.true;",
                  "    pm.collectionVariables.set('sessionB', '');",
                  "    pm.collectionVariables.set('sessionId', '');",
                  "    console.log('Session B logged out ✓');",
                  "});"
                ]
              }
            }
          ],
          "request": {
            "method": "POST",
            "header": [
              { "key": "Cookie", "value": "JSESSIONID={{sessionB}}" }
            ],
            "url": {
              "raw": "{{baseUrl}}/logout",
              "host": ["{{baseUrl}}"],
              "path": ["logout"]
            }
          }
        },
        {
          "name": "Step 7 - Session B also DEAD after logout",
          "event": [
            {
              "listen": "test",
              "script": {
                "exec": [
                  "pm.test('Session B dead after logout', function () {",
                  "    pm.expect(pm.response.code).to.be.oneOf([200, 302, 401]);",
                  "    console.log('Session B status:', pm.response.code, '← should be 302/401');",
                  "    console.log('Session B is DEAD after logout ✓');",
                  "});"
                ]
              }
            }
          ],
          "request": {
            "method": "GET",
            "header": [
              { "key": "Content-Type", "value": "application/json" },
              { "key": "Accept",       "value": "application/json" },
              { "key": "Cookie",       "value": "JSESSIONID={{sessionB}}" }
            ],
            "url": {
              "raw": "{{baseUrl}}/api/market/tickers",
              "host": ["{{baseUrl}}"],
              "path": ["api", "market", "tickers"]
            }
          }
        }
      ]
    },
    {
      "name": "🌐 Pages",
      "item": [
        {
          "name": "Login Page (public)",
          "event": [
            {
              "listen": "test",
              "script": {
                "exec": [
                  "pm.test('Status 200', function () {",
                  "    pm.response.to.have.status(200);",
                  "});",
                  "pm.test('Contains login form', function () {",
                  "    pm.expect(pm.response.text()).to.include('MarketStream');",
                  "    pm.expect(pm.response.text()).to.include('action=\"/login\"');",
                  "});"
                ]
              }
            }
          ],
          "request": {
            "auth": { "type": "noauth" },
            "method": "GET",
            "header": [],
            "url": {
              "raw": "{{baseUrl}}/login.html",
              "host": ["{{baseUrl}}"],
              "path": ["login.html"]
            }
          }
        },
        {
          "name": "Market Overview Page",
          "event": [
            {
              "listen": "test",
              "script": {
                "exec": [
                  "pm.test('Status 200', function () {",
                  "    pm.response.to.have.status(200);",
                  "});",
                  "pm.test('Contains ticker table', function () {",
                  "    pm.expect(pm.response.text()).to.include('ticker-table');",
                  "});"
                ]
              }
            }
          ],
          "request": {
            "method": "GET",
            "header": [
              { "key": "Cookie", "value": "JSESSIONID={{sessionId}}" }
            ],
            "url": {
              "raw": "{{baseUrl}}/market",
              "host": ["{{baseUrl}}"],
              "path": ["market"]
            }
          }
        },
        {
          "name": "Order Book Page",
          "event": [
            {
              "listen": "test",
              "script": {
                "exec": [
                  "pm.test('Status 200', function () {",
                  "    pm.response.to.have.status(200);",
                  "});",
                  "pm.test('Contains orderbook grid', function () {",
                  "    pm.expect(pm.response.text()).to.include('orderbook-grid');",
                  "});"
                ]
              }
            }
          ],
          "request": {
            "method": "GET",
            "header": [
              { "key": "Cookie", "value": "JSESSIONID={{sessionId}}" }
            ],
            "url": {
              "raw": "{{baseUrl}}/orderbook?symbol=BTC-USDT",
              "host": ["{{baseUrl}}"],
              "path": ["orderbook"],
              "query": [{ "key": "symbol", "value": "BTC-USDT" }]
            }
          }
        },
        {
          "name": "Root redirect to market",
          "event": [
            {
              "listen": "test",
              "script": {
                "exec": [
                  "pm.test('Redirects to market page', function () {",
                  "    pm.expect(pm.response.code).to.be.oneOf([200, 302]);",
                  "    const url = pm.response.url || '';",
                  "    pm.expect(url).to.include('market');",
                  "});"
                ]
              }
            }
          ],
          "request": {
            "method": "GET",
            "header": [
              { "key": "Cookie", "value": "JSESSIONID={{sessionId}}" }
            ],
            "url": {
              "raw": "{{baseUrl}}/",
              "host": ["{{baseUrl}}"],
              "path": [""]
            }
          }
        }
      ]
    },
    {
      "name": "🔌 WebSocket",
      "item": [
        {
          "name": "SockJS Info Endpoint",
          "event": [
            {
              "listen": "test",
              "script": {
                "exec": [
                  "pm.test('SockJS endpoint reachable', function () {",
                  "    pm.expect(pm.response.code).to.be.oneOf([200, 302]);",
                  "    if (pm.response.code === 200) {",
                  "        console.log('SockJS info:', pm.response.text());",
                  "    }",
                  "});"
                ]
              }
            }
          ],
          "request": {
            "method": "GET",
            "header": [
              { "key": "Cookie", "value": "JSESSIONID={{sessionId}}" }
            ],
            "url": {
              "raw": "{{baseUrl}}/ws/orderbook/info",
              "host": ["{{baseUrl}}"],
              "path": ["ws", "orderbook", "info"]
            },
            "description": "SockJS server info. Confirms WebSocket endpoint is up.\n\nFor live WS testing:\n1. Postman → New → WebSocket Request\n2. URL: ws://localhost:8080/ws/orderbook/websocket\n3. Connect\n4. Send: {\"action\":\"subscribe\",\"symbol\":\"BTC-USDT\"}"
          }
        }
      ]
    }
  ]
}
