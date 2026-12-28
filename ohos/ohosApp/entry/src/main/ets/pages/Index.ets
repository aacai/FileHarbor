import {
  KRNativeRenderController,
  KRPageData,
  KRRenderNativeMode,
  KRRouterParams,
  Kuikly,
} from '@kuikly-open/render';
import globalNativeManager from '../kuikly/MyNativeManager';
import { KuiklyViewDelegate } from '../kuikly/KuiklyViewDelegate';
import { LaunchParams } from '../kuikly/LaunchParams';
import { hilog } from '@kit.PerformanceAnalysisKit';
import router from '@ohos.router';
import pasteboard from '@ohos.pasteboard';

const DEFAULT_PAGE = 'fileharbor_filemanager';
const VALID_PAGES: string[] = [
  DEFAULT_PAGE,
  'fileharbor_download',
  'fileharbor_signature_manager',
  'fileharbor_signature_picker',
  'fileharbor_text_editor',
  'fileharbor_home',
];

@Entry
@Component
struct Index {
  private kuiklyViewDelegate = new KuiklyViewDelegate();
  private kuiklyController: KRNativeRenderController | null = null;
  private pageName: string = DEFAULT_PAGE;
  private pageData: KRPageData = {};
  @State showKuikly: boolean = false;

  aboutToAppear(): void {
    const params = router.getParams() as Record<string, Object>;
    const requested = (params?.pageName as string) || LaunchParams.pageName || DEFAULT_PAGE;
    this.pageName = VALID_PAGES.includes(requested) ? requested : DEFAULT_PAGE;
    this.pageData = KRRouterParams.resolvePageData(params);
    hilog.info(0x30, 'FileHarbor', 'Kuikly load pageName: %{public}s (requested %{public}s)',
      this.pageName, requested);
    this.showKuikly = true;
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

  private showExceptionDialog(stack: string) {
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
  }

  build() {
    Stack({ alignContent: Alignment.TopStart }) {
      if (this.showKuikly) {
        Kuikly({
          pageName: this.pageName,
          pageData: this.pageData,
          delegate: this.kuiklyViewDelegate,
          executeMode: KRRenderNativeMode.Native,
          contextCode: '',
          useOhSharedPreferences: true,
          onControllerReadyCallback: (controller) => {
            this.kuiklyController = controller;
            controller.registerExceptionCallback((executeMode, stack) => {
              this.showExceptionDialog(stack);
            });
          },
          nativeManager: globalNativeManager,
        })
      }
    }
    .width('100%')
    .height('100%')
    .expandSafeArea([SafeAreaType.KEYBOARD]);
  }
}
