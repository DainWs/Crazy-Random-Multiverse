import { Scene } from 'phaser';
import Phaser from 'phaser';
import {
    GEAR_TEXTURE_KEY,
    GEAR_TEXTURE_SIZE,
    GEAR_TEXTURE_URL,
    PRELOADED_EVENT,
    SURROUNDINGS_GOLD_TEXTURE_KEY,
    SURROUNDINGS_GOLD_TEXTURE_URL
} from '@/core/Constants';
import { loadUiFonts } from '@/core/UiFonts';
import { paletteFill } from '@/game/utils/Palette';

class Preloader extends Scene {
    constructor () {
        super('Preloader');
    }

    preload ()
    {
        this.load.svg(GEAR_TEXTURE_KEY, GEAR_TEXTURE_URL, { width: GEAR_TEXTURE_SIZE, height: GEAR_TEXTURE_SIZE });
        this.load.image(SURROUNDINGS_GOLD_TEXTURE_KEY, SURROUNDINGS_GOLD_TEXTURE_URL);
    }

    init ()
    {
        //  A simple progress bar. This is the outline of the bar.
        this.add.rectangle(512, 384, 468, 32).setStrokeStyle(1, paletteFill('PRELOADER_BAR'));

        //  This is the progress bar itself. It will increase in size from the left based on the % of progress.
        const bar = this.add.rectangle(512-230, 384, 4, 28, paletteFill('PRELOADER_BAR'));

        //  Use the 'progress' event emitted by the LoaderPlugin to update the loading bar
        this.load.on('progress', (progress: number) => {

            //  Update the progress bar (our bar is 464px wide, so 100% = 464px)
            bar.width = 4 + (460 * progress);

        });
    }

    async create ()
    {
        await loadUiFonts();

        // Drawn at twice its size and shrunk back by the browser, it only comes out as the page draws it if no pixel is blended
        this.textures.get(SURROUNDINGS_GOLD_TEXTURE_KEY).setFilter(Phaser.Textures.FilterMode.NEAREST);

        //  When all the assets have loaded, it's often worth creating global objects here that the rest of the game can use.
        //  For example, you can define global animations here, so we can use them in other scenes.

        //  The scene to show follows the user state, which AppController watches from now on (UI-17).
        this.game.events.emit(PRELOADED_EVENT);

        //  The next scene is started from outside this one, so nothing else stops it and its bar would be drawn under the game.
        this.scene.stop();
    }
}

export { Preloader };