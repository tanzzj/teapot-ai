import type { TakeoutOrderCardProps } from './TakeoutOrderCard';
import type { TakeoutStore } from './TakeoutStoreList';

/**
 * 演示用假数据：外卖链路（店铺、菜品、地址、优惠）在本平台没有真实数据源，
 * 组件在调用方什么都没给时整卡回落到这里，便于单独挂载与 catalog 试渲染。
 * 只要给了数据（见各组件的 hasData 判定）就全量按真实数据渲染，绝不与 mock 混用。
 */

export const MOCK_STORES: TakeoutStore[] = [
  {
    name: '财记隆江猪脚饭(岗顶店)',
    logo: '/a2ui/takeout/store-caiji.jpg',
    badges: ['可堂食'],
    rating: 4.3,
    minOrder: 15,
    eta: 36,
    desc: '这家店猪脚饭分量十足，肉质鲜软糯，搭配新鲜青菜，口感细腻，香气扑鼻，...',
    items: [
      { name: '蜜汁叉烧饭（纯瘦叉）', image: '/a2ui/takeout/dish-honey-bbq.jpg', sales: '已售34', price: 13.8 },
      { name: '招牌猪脚饭 + 肉卷 + 卤...', image: '/a2ui/takeout/dish-pork-roll.jpg', sales: '已售100+', rank: '本店热销榜第9名', price: 15.88 },
      { name: '【超大份】超大份猪脚...', image: '/a2ui/takeout/dish-pork-feet.jpg', sales: '已售100+', rank: '7天内23人下单', price: 19.9 },
    ],
  },
  {
    name: '真功夫',
    logo: '/a2ui/takeout/store-zhengongfu.jpg',
    rating: 4.6,
    minOrder: 15,
    desc: '高分现蒸盖饭，菜品丰富，性价比超高',
    layout: 'dishes-right',
    items: [
      { name: '现蒸套餐', image: '/a2ui/takeout/dish-rice.jpg' },
      { name: '时蔬套餐', image: '/a2ui/takeout/dish-greens.jpg' },
      { name: '丰盛套餐', image: '/a2ui/takeout/dish-platter.jpg' },
    ],
  },
];

export const MOCK_ORDER: TakeoutOrderCardProps = {
  shop: { name: '财记隆江猪脚饭(岗顶店)', logo: '/a2ui/takeout/store-caiji.jpg' },
  items: [
    { name: '招牌猪脚饭 + 肉卷 + 卤...', image: '/a2ui/takeout/dish-pork-roll.jpg', spec: '默认规格', price: 15.88, qty: 1 },
    { name: '蜜汁叉烧饭（纯瘦叉）', image: '/a2ui/takeout/dish-honey-bbq.jpg', spec: '纯瘦叉', price: 13.8, qty: 1 },
  ],
  rows: [
    { label: '送达时间', value: '以商家出餐为准', clickable: true },
    { label: '配送至', hint: '点击选择配送地址' },
    { label: '备注', hint: '点击说明对商家的要求' },
    { label: '其他费用', hint: '以结算页为准' },
    { label: '总计', value: '¥29.68', tone: 'total' },
  ],
  actions: [
    { text: '继续选餐', kind: 'ghost' },
    { text: '去结算', kind: 'primary' },
  ],
};
