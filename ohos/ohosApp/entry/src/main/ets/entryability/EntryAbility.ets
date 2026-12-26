import { AbilityConstant, UIAbility, Want } from '@kit.AbilityKit';
import { hilog } from '@kit.PerformanceAnalysisKit';
import { window } from '@kit.ArkUI';
import { KuiklyRenderAdapterManager } from '@kuikly-open/render';
import { AppKRLogAdapter } from '../kuikly/adapters/AppKRLogAdapter';
import { AppKRRouterAdapter } from '../kuikly/adapters/AppKRRouterAdapter';
import { LaunchParams } from '../kuikly/LaunchParams';
import Napi from 'libkuikly_entry.so';

export default class EntryAbility extends UIAbility {
  onCreate(want: Want, launchParam: AbilityConstant.LaunchParam): void {
    hilog.info(0x30, 'FileHarbor', 'Ability onCreate');
    const pageName = want?.parameters?.['pageName'];
    LaunchParams.pageName = typeof pageName === 'string' ? pageName : '';
  }

  onWindowStageCreate(windowStage: window.WindowStage): void {
    KuiklyRenderAdapterManager.krLogAdapter = new AppKRLogAdapter();
    KuiklyRenderAdapterManager.krRouterAdapter = new AppKRRouterAdapter();

    windowStage.loadContent('pages/Index', (err) => {
      if (err.code) {
        hilog.error(0x30, 'FileHarbor', 'Failed to load content: %{public}s', JSON.stringify(err) ?? '');
        return;
      }
      const context = getContext(this);
      AppStorage.setOrCreate('abilityContext', this.context);
      Napi.setResourceManager(context.resourceManager);
      Napi.setCacheDir(context.cacheDir);
      Napi.setResfileDir(context.resourceDir);
    });

    windowStage.getMainWindowSync().setWindowLayoutFullScreen(true);
  }

  onWindowStageDestroy(): void {
    hilog.info(0x30, 'FileHarbor', 'Ability onWindowStageDestroy');
  }
}
