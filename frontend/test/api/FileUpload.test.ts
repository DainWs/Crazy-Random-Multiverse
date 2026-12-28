import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { ServerUnreachableError } from '@/api/models/ApiException';
import { uploadForm } from '@/api/models/FileUpload';

type ProgressListener = (event: { loaded: number; total: number }) => void;

/** Stands for the XMLHttpRequest of the browser: the test decides what the network does. */
class FakeUploadRequest {
    public static last: FakeUploadRequest;

    public readonly upload: { onprogress?: ProgressListener; onload?: () => void } = {};
    public readonly open = vi.fn();
    public readonly send = vi.fn();
    public readonly abort = vi.fn(() => this.onabort?.());
    public onload?: () => void;
    public onerror?: () => void;
    public onabort?: () => void;
    public status = 0;
    public responseText = '';

    public constructor() {
        FakeUploadRequest.last = this;
    }

    public answer(status: number, body: object) {
        this.status = status;
        this.responseText = JSON.stringify(body);
        this.onload!();
    }
}

// UI-38
describe('uploadForm', () => {
    const form = new FormData();
    let cancellation: AbortController;
    let onProgress: ReturnType<typeof vi.fn<(sentShare: number) => void>>;

    const upload = () => {
        return uploadForm('/party/code/deck', form, { onProgress, signal: cancellation.signal });
    };

    beforeEach(() => {
        vi.clearAllMocks();
        vi.stubGlobal('XMLHttpRequest', FakeUploadRequest);
        cancellation = new AbortController();
        onProgress = vi.fn();
    });

    afterEach(() => {
        vi.unstubAllGlobals();
    });

    it('sends the form with POST', () => {
        void upload();

        const { open, send } = FakeUploadRequest.last;
        expect([open.mock.lastCall, send.mock.lastCall]).toEqual([['POST', '/party/code/deck'], [form]]);
    });

    it('gives the answer of the server, whatever its status', async () => {
        const request = upload();

        FakeUploadRequest.last.answer(400, { key: 'exception.deck.too_large' });

        const response = await request;
        expect([response.status, await response.json()]).toEqual([400, { key: 'exception.deck.too_large' }]);
    });

    it('tells the share already sent', () => {
        void upload();

        FakeUploadRequest.last.upload.onprogress!({ loaded: 37, total: 100 });

        expect(onProgress).toHaveBeenLastCalledWith(0.37);
    });

    it('tells when everything was sent', () => {
        void upload();

        FakeUploadRequest.last.upload.onload!();

        expect(onProgress).toHaveBeenLastCalledWith(1);
    });

    // UI-24
    it('fails with ServerUnreachableError when there is no answer', async () => {
        const request = upload();

        FakeUploadRequest.last.onerror!();

        await expect(request).rejects.toBeInstanceOf(ServerUnreachableError);
    });

    it('stops sending when the signal is aborted', async () => {
        const request = upload();

        cancellation.abort();

        await expect(request).rejects.toBe(cancellation.signal.reason);
        expect(FakeUploadRequest.last.abort).toHaveBeenCalledTimes(1);
    });
});
