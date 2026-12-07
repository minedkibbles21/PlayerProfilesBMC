export type FileKind =
  | 'java-main'
  | 'java-custom'
  | 'bedrock-main'
  | 'bedrock-custom'
  | 'webhook'
  | 'config';

export interface WorkspaceFile {
  path: string;
  kind: FileKind;
  rawYaml: string;
}

export interface JavaFillItems {
  enabled: boolean;
  material: string;
  name: string;
  lore: string[];
  customModelData: number;
  itemModel?: string;
}

export interface JavaMenuItem {
  id: string;
  type: string;
  material: string;
  amount: number;
  name: string;
  slots: number[];
  glowing: boolean;
  hideAttributes: boolean;
  customModelData: number;
  itemModel?: string;
  onlyOwner: boolean;
  onlyVisitor: boolean;
  usePermission: boolean;
  permission: string;
  priority?: number;
  lore: string[];
  leftClickCommands: string[];
  rightClickCommands: string[];
}

export interface JavaMenuConfig {
  title: string;
  size: number;
  bedrockMenu?: string;
  fillItems: JavaFillItems;
  items: JavaMenuItem[];
}

export type BedrockFormType = 'SIMPLE' | 'MODAL' | 'CUSTOM';
export type BedrockIconType = 'NONE' | 'URL' | 'PATH';
export type BedrockElementType = 'DROPDOWN' | 'INPUT' | 'TOGGLE' | 'SLIDER' | 'LABEL';

export interface BedrockConditionSpec {
  permission?: string;
  zmenuRequired?: boolean;
  targetLockedRequired?: boolean;
  successActions: string[];
  denyActions: string[];
}

export interface BedrockButtonSpec {
  id: string;
  text: string;
  iconType: BedrockIconType;
  icon: string;
  onlyOwner: boolean;
  onlyVisitor: boolean;
  usePermission: boolean;
  permission: string;
  priority: number;
  actions: string[];
  condition?: BedrockConditionSpec;
}

export interface BedrockModalSpec {
  button1: string;
  button2: string;
  button1Actions: string[];
  button2Actions: string[];
}

export interface BedrockElementSpec {
  id: string;
  type: BedrockElementType;
  label: string;
  placeholder: string;
  defaultValue: string;
  options: string[];
  min: number;
  max: number;
  step: number;
}

export interface BedrockMenuConfig {
  formType: BedrockFormType;
  title: string;
  content: string;
  showAvatarHeader: boolean;
  buttons: BedrockButtonSpec[];
  modal?: BedrockModalSpec;
  elements: BedrockElementSpec[];
  submitActions: string[];
}

export interface WebhookFieldSpec {
  name: string;
  value: string;
  inline: boolean;
}

export interface WebhookEmbedSpec {
  title: string;
  description: string;
  color: string;
  thumbnailUrl: string;
  imageUrl: string;
  footer: string;
  timestamp: boolean;
  fields: WebhookFieldSpec[];
}

export interface WebhookConfigSpec {
  enabled: boolean;
  url: string;
  username: string;
  avatarUrl: string;
  content: string;
  embeds: WebhookEmbedSpec[];
}

export interface MockContext {
  player: string;
  target: string;
  nickname: string;
  rank: string;
  journeyLevel: string;
  health: string;
  level: string;
  world: string;
  status: string;
  combat: string;
  category: string;
  reason: string;
  args: string;
  ping: string;
}

export type PlatformScope = 'both' | 'java' | 'bedrock' | 'webhook';
export type IssueSeverity = 'error' | 'warning' | 'info';

export interface ValidationIssue {
  id: string;
  severity: IssueSeverity;
  platform: PlatformScope;
  filePath: string;
  subject: string;
  message: string;
  fixHint: string;
}

export interface MenuParityStatus {
  javaFile: string;
  javaReady: boolean;
  bedrockFile: string | null;
  bedrockMode: 'explicit' | 'auto-converted' | 'zmenu-delegated' | 'missing';
  bedrockReady: boolean;
  errors: number;
  warnings: number;
}

export interface ValidationReport {
  issues: ValidationIssue[];
  parity: MenuParityStatus[];
  errorCount: number;
  warningCount: number;
  javaReadyCount: number;
  bedrockReadyCount: number;
}

export type ViewerRole = 'visitor' | 'owner' | 'staff';
export type StudioMode = 'grid' | 'bedrock' | 'webhooks' | 'texture' | 'parity';
