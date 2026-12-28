import { ServerUnreachableError } from '@/api/models/ApiException';

interface UploadOptions {
    /** Called with the share already sent, from 0 to 1. With 1 everything was sent, and only the answer is missing. */
    onProgress: (sentShare: number) => void;
    /** Aborting it stops the upload, which fails with the reason of the signal. */
    signal: AbortSignal;
}

/** Sends a file and gives its answer as `request` does. It uses XMLHttpRequest because `fetch` does not tell the progress. */
const uploadForm = (url: string, form: FormData, { onProgress, signal }: UploadOptions): Promise<Response> => {
    return new Promise((resolve, reject) => {
        signal.throwIfAborted();

        const upload = new XMLHttpRequest();
        const stop = () => {
            upload.abort();
        };
        signal.addEventListener('abort', stop);

        upload.upload.onprogress = ({ loaded, total }) => {
            const sentShare = loaded / total;
            onProgress(sentShare);
        };
        upload.upload.onload = () => {
            const everythingSent = 1;
            onProgress(everythingSent);
        };
        upload.onload = () => {
            const response = new Response(upload.responseText || null, { status: upload.status });
            resolve(response);
        };
        upload.onerror = () => {
            reject(new ServerUnreachableError());
        };
        upload.onabort = () => {
            reject(signal.reason);
        };
        upload.onloadend = () => {
            signal.removeEventListener('abort', stop);
        };

        upload.open('POST', url);
        upload.send(form);
    });
};

export type { UploadOptions };
export { uploadForm };
