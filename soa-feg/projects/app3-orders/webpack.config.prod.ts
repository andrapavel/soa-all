import webpackConfig from './webpack.config';
import {Configuration} from 'webpack';

export const prodWebpackConfig: Configuration = {
  ...webpackConfig,
  output: {
    publicPath: 'http://localhost:4205/', // production server,
    uniqueName: 'orders',
  },
};

export default prodWebpackConfig;
