import { IKRRouterAdapter, KRJsonValue, KRRecord } from '@kuikly-open/render';
import router from '@ohos.router';
import { common } from '@kit.AbilityKit';

export class AppKRRouterAdapter implements IKRRouterAdapter {
  openPage(context: common.UIAbilityContext, pageName: string, pageData: KRRecord): void {
    this.pushPage(pageName, pageData);
  }

  openPageWithKRJson(context: common.UIAbilityContext, pageName: string, pageData: KRJsonValue): void {
    this.pushPage(pageName, pageData);
  }

  closePage(context: common.UIAbilityContext): void {
    router.back();
  }

  private pushPage(pageName: string, pageData: KRRecord | KRJsonValue): void {
    router.pushUrl({
      url: 'pages/Index',
      params: { pageName, pageData }
    });
  }
}
