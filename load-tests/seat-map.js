import http from 'k6/http';
import { check } from 'k6';

// 50 virtual users, each sending requests as fast as they can, for 30 seconds
export const options = {
    vus: 50,
    duration: '30s',
};

export default function () {
    const res = http.get('http://localhost:8080/api/events/1/seats');
    check(res, { 'status is 200': (r) => r.status === 200 });
}