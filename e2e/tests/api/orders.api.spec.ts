import { test, expect } from '@playwright/test';

// Student: STUDENT_ID
const STUDENT_ID = '202310788';

test.describe(`Orders API [${STUDENT_ID}]`, () => {
  test('valid request returns 201 with id, status and total', async ({ request }) => {
    const response = await request.post('/api/orders', {
      data: { customerId: `C-${STUDENT_ID}`, quantity: 2, unitPrice: 30 },
    });

    expect(response.status()).toBe(201);
    const body = await response.json();
    expect(body.id).toBeTruthy();
    expect(body.status).toBe('PAID');
    expect(body.total).toBeCloseTo(60, 2);
  });

  test('total applies no discount at subtotal of exactly 100', async ({ request }) => {
    const response = await request.post('/api/orders', {
      data: { customerId: `C-${STUDENT_ID}`, quantity: 1, unitPrice: 100 },
    });

    expect(response.status()).toBe(201);
    expect((await response.json()).total).toBeCloseTo(100, 2);
  });

  test('total applies 10% discount when subtotal is above 100', async ({ request }) => {
    const response = await request.post('/api/orders', {
      data: { customerId: `C-${STUDENT_ID}`, quantity: 4, unitPrice: 30 },
    });

    expect(response.status()).toBe(201);
    expect((await response.json()).total).toBeCloseTo(108, 2);
  });

  test('empty customer id returns 400', async ({ request }) => {
    const response = await request.post('/api/orders', {
      data: { customerId: '', quantity: 1, unitPrice: 10 },
    });

    expect(response.status()).toBe(400);
    expect(await response.text()).toContain('Customer id is required');
  });

  test('quantity of zero returns 400', async ({ request }) => {
    const response = await request.post('/api/orders', {
      data: { customerId: `C-${STUDENT_ID}`, quantity: 0, unitPrice: 10 },
    });

    expect(response.status()).toBe(400);
    expect(await response.text()).toContain('Quantity must be positive');
  });

  test('unknown order id returns 404', async ({ request }) => {
    const response = await request.get('/api/orders/does-not-exist');

    expect(response.status()).toBe(404);
  });

  test('created order can be read back by id', async ({ request }) => {
    const created = await request.post('/api/orders', {
      data: { customerId: `C-${STUDENT_ID}`, quantity: 3, unitPrice: 10 },
    });
    expect(created.status()).toBe(201);
    const order = await created.json();

    const read = await request.get(`/api/orders/${order.id}`);

    expect(read.status()).toBe(200);
    const body = await read.json();
    expect(body.id).toBe(order.id);
    expect(body.customerId).toBe(`C-${STUDENT_ID}`);
    expect(body.total).toBeCloseTo(30, 2);
  });
});