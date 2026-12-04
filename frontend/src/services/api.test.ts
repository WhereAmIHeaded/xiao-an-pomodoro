import { afterEach, describe, expect, it, vi } from 'vitest'
import { ApiError, request, setToken } from './api'
afterEach(() => { setToken(null); vi.unstubAllGlobals() })
describe('secure API transport', () => {
  it('gets CSRF first and sends both cookie credentials and JWT on writes', async () => {
    const fetcher = vi.fn().mockResolvedValueOnce(new Response(JSON.stringify({ headerName: 'X-XSRF-TOKEN', token: 'test-csrf' }))).mockResolvedValueOnce(new Response(JSON.stringify({ id: 7 })))
    vi.stubGlobal('fetch', fetcher); setToken('test-jwt')
    await expect(request('/study/sessions', 'POST', {})).resolves.toEqual({ id: 7 })
    expect(fetcher.mock.calls[0][0]).toBe('/api/1.0/csrf-token/public')
    expect(fetcher.mock.calls[1][1]).toMatchObject({ credentials: 'include', headers: { Authorization: 'Bearer test-jwt', 'X-XSRF-TOKEN': 'test-csrf' }, body: '{}' })
  })
  it('omits JWT on public requests and supports text responses', async () => {
    const fetcher = vi.fn().mockResolvedValue(new Response('Contact status text')); vi.stubGlobal('fetch', fetcher); setToken('test-jwt')
    await expect(request('/contacts/public?status=open', 'GET', undefined, true)).resolves.toBe('Contact status text')
    expect(fetcher.mock.calls[0][1].headers.Authorization).toBeUndefined()
  })
  it('preserves a 404 for the missing submission lookup', async () => { vi.stubGlobal('fetch', vi.fn().mockResolvedValue(new Response('{"message":"Resource unavailable"}', { status: 404 }))); await expect(request('/study/sessions/submissions/test-id')).rejects.toMatchObject({ status: 404 }) })
  it('reports field errors instead of swallowing validation details', async () => { vi.stubGlobal('fetch', vi.fn().mockResolvedValue(new Response('{"email":"Already registered"}', { status: 409 }))); await expect(request('/auth/register/public')).rejects.toThrow('email: Already registered') })
  it('signals expiry only for authenticated routes', async () => {
    const dispatchEvent = vi.fn(); vi.stubGlobal('window', { dispatchEvent }); vi.stubGlobal('fetch', vi.fn().mockResolvedValue(new Response('', { status: 401 })))
    await expect(request('/study/sessions/submissions/test-id')).rejects.toBeInstanceOf(ApiError); expect(dispatchEvent).toHaveBeenCalledOnce()
  })
})
