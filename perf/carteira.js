// =============================================================================
// Teste de carga k6 (Módulo 13) — Vértice Invest
//   docker run --rm -i --network host -e BASE_URL=http://localhost:8085 \
//     grafana/k6:2.3.0 run - < perf/carteira.js
// Os limiares (thresholds) espelham os SLOs de observability/slo.json: se forem violados,
// o k6 sai com código ≠ 0 e o job "perf-gate" do CI reprova.
// =============================================================================
import http from 'k6/http';
import { check, group, sleep } from 'k6';

const BASE = __ENV.BASE_URL || 'http://localhost:8085';
const EMAIL = __ENV.K6_EMAIL || 'investidor@vertice.local';
const SENHA = __ENV.K6_SENHA || 'Investidor@2026';

export const options = {
  scenarios: {
    investidores: {
      executor: 'ramping-vus',
      startVUs: 0,
      stages: [
        { duration: '15s', target: 10 },
        { duration: '40s', target: 10 },
        { duration: '10s', target: 0 },
      ],
      gracefulRampDown: '5s',
    },
  },
  thresholds: {
    http_req_failed: ['rate<0.01'],
    'http_req_duration{tipo:listagem}': ['p(95)<200'],
    'http_req_duration{tipo:consulta}': ['p(95)<100'],
    checks: ['rate>0.99'],
  },
};

/** Faz login uma vez e entrega o JWT para todos os usuários virtuais. */
export function setup() {
  const r = http.post(`${BASE}/api/auth/login`, JSON.stringify({ email: EMAIL, senha: SENHA }), {
    headers: { 'Content-Type': 'application/json' },
  });
  check(r, { 'login 200': (x) => x.status === 200 });
  const token = r.json('token');
  const carteiras = http.get(`${BASE}/api/carteiras`, { headers: { Authorization: `Bearer ${token}` } });
  const ids = (carteiras.json('content') || []).map((c) => c.id);
  return { token, carteiraId: ids[0] };
}

export default function (dados) {
  const params = (tipo) => ({
    headers: { Authorization: `Bearer ${dados.token}` },
    tags: { tipo },
  });

  group('listagens paginadas', () => {
    const acoes = http.get(`${BASE}/api/acoes?size=20`, params('listagem'));
    check(acoes, { 'catálogo 200': (r) => r.status === 200 });
    const ops = http.get(`${BASE}/api/operacoes?size=20`, params('listagem'));
    check(ops, { 'operações 200': (r) => r.status === 200 });
  });

  group('consultas da carteira', () => {
    if (dados.carteiraId) {
      const resumo = http.get(`${BASE}/api/carteiras/${dados.carteiraId}/resumo`, params('consulta'));
      check(resumo, { 'resumo 200': (r) => r.status === 200 });
    }
    const me = http.get(`${BASE}/api/auth/me`, params('consulta'));
    check(me, { 'me 200': (r) => r.status === 200 });
  });

  sleep(1);
}
