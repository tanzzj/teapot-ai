import { useEffect } from 'react';
import { Drawer } from 'antd';
import {
  SparkMessageLine,
  SparkRoboticsLine,
  SparkSettingLine,
  SparkSpaceManagementLine,
  SparkTrueLine,
} from '@agentscope-ai/icons';
import { useNavigate } from 'react-router-dom';
import { useAuthStore } from '../store/auth';
import { useWorkspaceStore } from '../store/workspace';
import UserMenu from './UserMenu';
import { ROLE_LABEL } from './UserFooter';

/** 菜单行：左图标 + 标签 + 右侧灰色辅助文案，整行可点（按压态见 index.css .teapot-nav-row） */
function NavRow(props: { icon: React.ReactNode; label: string; onClick: () => void }) {
  return (
    <div
      className="teapot-nav-row"
      onClick={props.onClick}
      style={{
        display: 'flex',
        alignItems: 'center',
        gap: 14,
        height: 52,
        padding: '0 24px',
        cursor: 'pointer',
        flexShrink: 0,
      }}
    >
      <span style={{ display: 'inline-flex', color: 'rgba(26, 26, 29, 0.85)' }}>{props.icon}</span>
      <span
        style={{
          flex: 1,
          minWidth: 0,
          fontSize: 16,
          color: '#1a1a1d',
          overflow: 'hidden',
          textOverflow: 'ellipsis',
          whiteSpace: 'nowrap',
        }}
      >
        {props.label}
      </span>
    </div>
  );
}

/** 组间分隔线：两侧留边距的细灰线 */
function Divider() {
  return <div style={{ borderTop: '1px solid #e6e7eb', margin: '8px 24px', flexShrink: 0 }} />;
}

/**
 * 移动端侧边栏（左抽屉）：浅色面板覆盖约 85% 屏宽，
 * 品牌头 + 图标菜单行（对话/Agent）+ 分隔线 + 空间切换组 + 底部用户行（头像/角色胶囊 + 圆形设置按钮）。
 * 取代原顶栏下拉菜单：导航跳转后关闭；空间切换保持打开以便连续切换（打勾即时更新）。
 */
export default function MobileNavDrawer(props: { open: boolean; onClose: () => void }) {
  const { open, onClose } = props;
  const navigate = useNavigate();
  const { user, hasRole } = useAuthStore();
  const { workspaces, activeId, loaded, load, setActive } = useWorkspaceStore();

  useEffect(() => {
    if (!loaded) {
      load();
    }
  }, [loaded, load]);

  const primary = (user?.roles || '').split(',').map((r) => r.trim())[0] || '';
  const roleLabel = ROLE_LABEL[primary] || primary || '';

  const nav = [{ key: '/chat', label: '对话', icon: <SparkMessageLine size={20} /> }];
  if (hasRole('admin', 'developer')) {
    nav.push({ key: '/agents', label: 'Agent', icon: <SparkRoboticsLine size={20} /> });
  }

  const wsEntries = [
    { key: 'ws:personal', label: '个人空间', id: null as number | null },
    ...workspaces
      .filter((w) => w.id !== null && w.id !== undefined)
      .map((w) => ({ key: `ws:${w.id}`, label: w.workspaceName, id: w.id as number })),
  ];
  const activeKey = activeId === null ? 'ws:personal' : `ws:${activeId}`;

  return (
    <Drawer
      open={open}
      onClose={onClose}
      placement="left"
      width="min(85vw, 360px)"
      title={null}
      closable={false}
      styles={{
        content: { background: '#f7f8fa', boxShadow: '2px 0 12px rgba(0, 0, 0, 0.06)' },
        body: { padding: 0, background: '#f7f8fa', display: 'flex', flexDirection: 'column' },
        mask: { background: 'rgba(0, 0, 0, 0.08)' },
      }}
    >
      {/* 品牌头 */}
      <div style={{ display: 'flex', alignItems: 'center', gap: 10, padding: '18px 24px 10px', flexShrink: 0 }}>
        <img src="/logo.png" alt="Teapot AI" style={{ width: 28, height: 28, borderRadius: 999, display: 'block' }} />
        <span style={{ fontSize: 20, fontWeight: 600, color: '#1a1a1d' }}>Teapot AI</span>
      </div>

      <div className="teapot-scroll-hide" style={{ flex: 1, minHeight: 0, overflowY: 'auto' }}>
        {nav.map((i) => (
          <NavRow
            key={i.key}
            icon={i.icon}
            label={i.label}
            onClick={() => {
              navigate(i.key);
              onClose();
            }}
          />
        ))}
        <Divider />
        {wsEntries.map((w) => (
          <NavRow
            key={w.key}
            icon={w.key === activeKey ? <SparkTrueLine size={20} /> : <SparkSpaceManagementLine size={20} />}
            label={w.label}
            onClick={() => setActive(w.id)}
          />
        ))}
      </div>

      {/* 底部用户行：头像 + 用户名 + 角色胶囊；右侧圆形设置按钮（仅 admin） */}
      <div
        style={{
          display: 'flex',
          alignItems: 'center',
          gap: 12,
          padding: '12px 20px calc(12px + env(safe-area-inset-bottom))',
          flexShrink: 0,
        }}
      >
        <div style={{ flex: 1, minWidth: 0 }}>
          <UserMenu
            showName
            nameSize={16}
            avatarSize={40}
            subtitle={
              roleLabel ? (
                <span
                  style={{
                    display: 'inline-block',
                    marginTop: 2,
                    fontSize: 10,
                    lineHeight: '16px',
                    padding: '0 6px',
                    borderRadius: 4,
                    background: 'rgba(26, 26, 29, 0.06)',
                    color: 'rgba(26, 26, 29, 0.55)',
                  }}
                >
                  {roleLabel}
                </span>
              ) : undefined
            }
          />
        </div>
        {hasRole('admin') && (
          <button
            type="button"
            className="teapot-nav-gear"
            aria-label="系统配置"
            onClick={() => {
              navigate('/system');
              onClose();
            }}
          >
            <SparkSettingLine size={20} />
          </button>
        )}
      </div>
    </Drawer>
  );
}