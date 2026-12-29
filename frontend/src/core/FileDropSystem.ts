/** Something else can be dragged too, such as a text of the page, and that stays as the browser does it. */
const carriesFiles = (event: DragEvent): boolean => {
    return event.dataTransfer?.types.includes('Files') ?? false;
};

/** It listens before the page (`capture`), so a screen that uses the files can still accept them. */
const LISTENER_OPTIONS = { capture: true };

/** The browser opens a dropped file, which leaves the application, unless the page says that it takes care of it (UI-38). */
class FileDropSystem {
    public static start() {
        window.addEventListener('dragover', FileDropSystem.rejectFiles, LISTENER_OPTIONS);
        window.addEventListener('drop', FileDropSystem.rejectFiles, LISTENER_OPTIONS);
    }

    public static stop() {
        window.removeEventListener('dragover', FileDropSystem.rejectFiles, LISTENER_OPTIONS);
        window.removeEventListener('drop', FileDropSystem.rejectFiles, LISTENER_OPTIONS);
    }

    private static readonly rejectFiles = (event: DragEvent) => {
        if (carriesFiles(event)) {
            event.preventDefault();
            event.dataTransfer!.dropEffect = 'none';
        }
    };
}

export { carriesFiles };
export default FileDropSystem;
