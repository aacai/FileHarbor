import { KRNativeRenderController, KRPageData, KRRouterParams, Kuikly } from '@kuikly-open/render';
import globalNativeManager from '../kuikly/MyNativeManager';
import { KuiklyViewDelegate } from '../kuikly/KuiklyViewDelegate';
import { LaunchParams } from '../kuikly/LaunchParams';
import { hilog } from '@kit.PerformanceAnalysisKit';
import router from '@ohos.router';
import pasteboard from '@ohos.pasteboard';

@Entry
@Component
struct Index {
  private kuiklyViewDelegate = new KuiklyViewDelegate();
  private kuiklyController: KRNativeRenderController | null = null;
  private pageName: string = 'fileharbor_filemanager';
  private pageData: KRPageData = {};

  aboutToAppear(): void {
    const params = router.getParams() as Record<string, Object>;
    this.pageName = (params?.pageName as string) || LaunchParams.pageName || 'fileharbor_filemanager';
    this.pageData = KRRouterParams.resolvePageData(params);
  }

  onBackPress(): boolean | void {
    return this.kuiklyController?.onBackPress();
  }

  onPageShow(): void {
    this.kuiklyViewDelegate.pageDidAppear();
  }

  onPageHide(): void {
    this.kuiklyViewDelegate.pageDidDisappear();
  }

  build() {
    Stack({ alignContent: Alignment.TopStart }) {
      Kuikly({
        pageName: this.pageName,
        pageData: this.pageData,
        delegate: this.kuiklyViewDelegate,
        contextCode: '',
        useOhSharedPreferences: true,
        onControllerReadyCallback: (controller) => {
          this.kuiklyController = controller;
          controller.registerExceptionCallback((executeMode, stack) => {
            hilog.error(0x30, 'FileHarbor', 'Kuikly exception: %{public}s', stack);
            AlertDialog.show({
              title: '未捕获异常',
              message: stack,
              autoCancel: true,
              confirm: {
                value: '复制',
                style: DialogButtonStyle.HIGHLIGHT,
                action: () => {
                  pasteboard.getSystemPasteboard().setData(
                    pasteboard.createData(pasteboard.MIMETYPE_TEXT_PLAIN, stack)
                  );
                }
              }
            });
          });
        },
        nativeManager: globalNativeManager,
      });
    }
    .width('100%')
    .height('100%')
    .expandSafeArea([SafeAreaType.KEYBOARD]);
  }
}
