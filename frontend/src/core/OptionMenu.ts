import type { KeyAnswer, KeyName } from '@/core/KeyboardSystem';
import { computed, shallowRef } from 'vue';
import { MENU_CHOICE_WAIT_MS } from '@/core/Constants';
import EffectSettings from '@/core/EffectSettings';
import KeyboardSystem from '@/core/KeyboardSystem';

/** The selection and the choice of a list of options drawn as `VIEW-60` says, shared by the game menu and the main menu
 * (UI-36, UI-37): one option is always selected, and a chosen one waits before it acts. */
class OptionMenu<Option extends string> {
  private readonly options: readonly Option[];
  private readonly onChosen: (option: Option) => void;
  private readonly currentSelection;
  private readonly currentChoice = shallowRef<Option | undefined>(undefined);
  private timer: ReturnType<typeof setTimeout> | undefined;

  /** Read-only views for Vue components; computed does not wrap the value in a proxy. */
  public readonly selection;
  public readonly choice = computed(() => this.currentChoice.value);

  public constructor(options: readonly Option[], onChosen: (option: Option) => void) {
    this.options = options;
    this.onChosen = onChosen;
    this.currentSelection = shallowRef<Option>(options[0]);
    this.selection = computed(() => this.currentSelection.value);
  }

  /** Starts again from the first option, with nothing chosen. */
  public reset() {
    this.forgetChoice();
    this.currentSelection.value = this.options[0];
  }

  public forgetChoice() {
    clearTimeout(this.timer);
    this.currentChoice.value = undefined;
  }

  /** The pointer over an option selects it, unless one was chosen: then the selection stays (UI-36). */
  public select(option: Option) {
    if (this.currentChoice.value === undefined) {
      this.currentSelection.value = option;
    }
  }

  /** Moves the selection to the next option (`1`) or the previous one (`-1`), going round at both ends (UI-36). */
  public move(step: 1 | -1) {
    const index = this.options.indexOf(this.currentSelection.value);
    this.select(this.options[(index + step + this.options.length) % this.options.length]);
  }

  /** Chooses an option: it is shown chosen and, once the wait ends, `onChosen` runs. While it waits no other option can be chosen.
   * The wait is a non-essential effect, so without it the option acts at once (VIEW-60). */
  public choose(option: Option) {
    if (this.currentChoice.value === undefined) {
      this.currentSelection.value = option;
      this.currentChoice.value = option;
      const waitMs = EffectSettings.plays('NON_ESSENTIAL') ? MENU_CHOICE_WAIT_MS : 0;
      this.timer = setTimeout(() => this.act(option), waitMs);
    }
  }

  /** The keys that move the selection and choose, which keep their own selection and do not move the focus of the browser (UI-36). */
  public onKey(event: KeyboardEvent): KeyAnswer {
    const answers = new Map<KeyName, () => void>([
      ['FOCUS_NEXT', () => this.move(1)],
      ['ARROW_NEXT', () => this.move(1)],
      ['FOCUS_PREVIOUS', () => this.move(-1)],
      ['ARROW_PREVIOUS', () => this.move(-1)],
      ['CONFIRM', () => this.choose(this.currentSelection.value)]
    ]);

    const key = [...answers.keys()].find((candidate) => KeyboardSystem.matches(event, candidate));
    if (key) {
      answers.get(key)!();
    }

    return key ? 'USED_AND_STOPPED' : 'NOT_USED';
  }

  private act(option: Option) {
    this.forgetChoice();
    this.onChosen(option);
  }
}

export default OptionMenu;
