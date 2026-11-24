import Phaser from 'phaser';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { Preloader } from '@/scenes/Preloader';

describe('Preloader', () => {
    describe('create', () => {
        let stop: ReturnType<typeof vi.fn>;
        let setFilter: ReturnType<typeof vi.fn>;
        let fakeScene: Preloader;

        beforeEach(() => {
            stop = vi.fn();
            setFilter = vi.fn();
            fakeScene = {
                game: { events: { emit: vi.fn() } },
                scene: { stop },
                textures: { get: () => ({ setFilter }) }
            } as unknown as Preloader;
        });

        // VIEW-68
        it('blends no pixel of the surroundings when it draws them', async () => {
            await Preloader.prototype.create.call(fakeScene);

            expect(setFilter).toHaveBeenCalledWith(Phaser.Textures.FilterMode.NEAREST);
        });

        it('stops the scene after loading', async () => {
            await Preloader.prototype.create.call(fakeScene);

            expect(stop).toHaveBeenCalledOnce();
        });
    });
});
